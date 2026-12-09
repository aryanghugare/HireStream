package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.application.client.RemoteLookups;
import com.aryan.hirestream.application.entity.Application;
import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.application.service.ReviewService;
import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.exception.BadRequestException;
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

    /** Background path (after apply): never throws, a failure only leaves the application NOT_SCREENED. */
    public void screenQuietly(Long applicationId) {
        applications.findById(applicationId).ifPresent(a -> {
            try {
                ApplicationScreening s = screen(a);
                log.info("application {} screened: score {} -> {}", applicationId, s.getScore(), s.getShortlistStatus());
            } catch (RuntimeException e) {
                log.warn("AI screening of application {} failed, it stays NOT_SCREENED (employer can retry): {}",
                        applicationId, e.getMessage());
            }
        });
    }

    private ApplicationScreening screen(Application a) {
        JobResponse job = remote.job(a.getJobId());
        ResumeResponse resume;
        try {
            resume = remote.resumeOf(a.getCandidateId(), a.getResumeId());
        } catch (BadRequestException e) {
            throw new ResourceNotFoundException("The resume attached to this application is no longer available");
        }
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
