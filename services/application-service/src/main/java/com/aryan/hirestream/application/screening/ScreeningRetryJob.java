package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.application.repository.ApplicationRepository;
import com.aryan.hirestream.application.screening.ScreeningService.Outcome;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Screens applications the automatic run missed. The run right after applying can fail (AI rate
 * limit, ai-service restarting), and before this job such an application stayed NOT_SCREENED for
 * good unless the employer clicked "screen" by hand. It also picks up applications made before AI
 * screening existed.
 *
 * <p>Small batches on purpose: the free AI tier has a low per-minute limit. If the AI is
 * unavailable the batch stops at once and waits for the next run.
 */
@Component
@ConditionalOnProperty(name = "hirestream.screening.retry.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
class ScreeningRetryJob {

    static final int MAX_ATTEMPTS = 5;
    static final int BATCH_SIZE = 5;
    /** Leave fresh applications to the automatic run that starts right after applying. */
    static final Duration MIN_AGE = Duration.ofMinutes(2);
    /** No point screening an application that is already rejected, hired or withdrawn. */
    static final Set<ApplicationStatus> IN_PROGRESS = EnumSet.of(ApplicationStatus.PENDING, ApplicationStatus.REVIEWING,
            ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW_SCHEDULED);

    private final ApplicationRepository applications;
    private final ScreeningService screeningService;
    private final Clock clock;

    @Scheduled(initialDelayString = "${hirestream.screening.retry.initial-delay:PT1M}",
            fixedDelayString = "${hirestream.screening.retry.delay:PT10M}")
    void retryUnscreened() {
        List<Long> backlog = applications.findScreeningBacklog(IN_PROGRESS, MAX_ATTEMPTS,
                Instant.now(clock).minus(MIN_AGE), PageRequest.of(0, BATCH_SIZE));
        int screened = 0;
        for (Long id : backlog) {
            Outcome outcome = screeningService.screenQuietly(id);
            if (outcome == Outcome.SCREENED) {
                screened++;
            } else if (outcome == Outcome.AI_UNAVAILABLE) {
                break;   // don't burn the other applications' attempts on an outage
            }
        }
        if (!backlog.isEmpty()) {
            log.info("screening retry: {} of {} waiting applications screened", screened, backlog.size());
        }
    }
}
