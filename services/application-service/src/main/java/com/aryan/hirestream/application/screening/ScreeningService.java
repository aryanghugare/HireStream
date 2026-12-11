package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.application.service.ReviewService;
import com.aryan.hirestream.application.service.SubmittedResumes;
import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.exception.ConflictException;
import com.aryan.hirestream.common.exception.ResourceNotFoundException;
import com.aryan.hirestream.common.exception.ServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * AI screening of applications. Runs automatically in the background after each apply, and on
 * demand for the employer. Remote calls (job, resume, ai-service) happen outside any database
 * transaction; only the final save is transactional.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ScreeningService {

    /** Limits Gemini cost: an employer can't re-screen the same application in a loop. */
    static final Duration RESCREEN_COOLDOWN = Duration.ofMinutes(10);

    private final ApplicationRepository applications;
    private final ApplicationScreeningRepository screenings;
    private final ReviewService reviewService;
    private final RemoteLookups remote;
    private final SubmittedResumes submittedResumes;
    private final AiClient aiClient;
    private final TransactionTemplate tx;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ScreeningResponse get(Long employerId, Long applicationId) {
        reviewService.ownedByEmployer(employerId, applicationId);
        return screenings.findByApplicationId(applicationId).map(ScreeningResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("This application has not been screened yet"));
    }

    public ScreeningResponse rescreen(Long employerId, Long applicationId) {
        Application a = reviewService.ownedByEmployer(employerId, applicationId);
        screenings.findByApplicationId(applicationId)
                .filter(s -> s.getScreenedAt().isAfter(Instant.now(clock).minus(RESCREEN_COOLDOWN)))
                .ifPresent(s -> {
                    throw new ConflictException("This application was screened less than "
                            + RESCREEN_COOLDOWN.toMinutes() + " minutes ago");
                });
        try {
            return ScreeningResponse.from(screen(a));
        } catch (DataIntegrityViolationException e) {
            // the automatic screening saved its result at the same moment
            throw new ConflictException("This application is being screened right now, try again shortly");
        }
    }

    /** What a background screening run ended with. */
    public enum Outcome { SCREENED, FAILED, AI_UNAVAILABLE }

    /**
     * Background path (after apply, and the retry job): never throws. A failure leaves the
     * application NOT_SCREENED and is counted, so the retry job picks it up again later and
     * gives up after a few attempts.
     */
    public Outcome screenQuietly(Long applicationId) {
        Application a = applications.findById(applicationId).orElse(null);
        if (a == null) {
            return Outcome.FAILED;
        }
        try {
            ApplicationScreening s = screen(a);
            log.info("application {} screened: score {} -> {}", applicationId, s.getScore(), s.getShortlistStatus());
            return Outcome.SCREENED;
        } catch (RuntimeException e) {
            tx.executeWithoutResult(status -> applications.countFailedScreening(applicationId));
            log.warn("AI screening of application {} failed (attempt {}), it stays NOT_SCREENED for now: {}",
                    applicationId, a.getAiScreeningAttempts() + 1, e.getMessage());
            return e instanceof ServiceUnavailableException ? Outcome.AI_UNAVAILABLE : Outcome.FAILED;
        }
    }

    private ApplicationScreening screen(Application a) {
        JobResponse job = remote.job(a.getJobId());
        ResumeResponse resume = submittedResumes.of(a);   // what the candidate submitted, not today's version
        AiScreeningResult result;
        try {
            result = aiClient.screen(new AiScreeningRequest(job, resume));
        } catch (FeignException e) {
            log.warn("ai-service screening call failed: {}", e.getMessage());
            throw new ServiceUnavailableException("AI screening is unavailable right now, try again later");
        }
        return tx.execute(status -> save(a.getId(), result));
    }

    private ApplicationScreening save(Long applicationId, AiScreeningResult r) {
        ApplicationScreening s = screenings.findByApplicationId(applicationId).orElseGet(ApplicationScreening::new);
        s.setApplicationId(applicationId);
        s.setScore(r.score());
        s.setSkillsMatchScore(r.skillsMatchScore());
        s.setExperienceMatchScore(r.experienceMatchScore());
        s.setEducationMatchScore(r.educationMatchScore());
        s.setShortlistStatus(r.shortlistStatus());
        s.setMatchedSkills(r.matchedSkills());
        s.setMissingSkills(r.missingSkills());
        s.setStrengths(r.strengths());
        s.setConcerns(r.concerns());
        s.setSummary(r.summary());
        s.setModel(r.model());
        s.setScreenedAt(Instant.now(clock));
        ApplicationScreening saved = screenings.saveAndFlush(s);

        Application a = applications.findById(applicationId).orElseThrow();
        a.setAiScore(r.score());
        a.setAiShortlistStatus(r.shortlistStatus());
        applications.save(a);
        return saved;
    }
}
