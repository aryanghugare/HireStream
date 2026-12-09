package com.aryan.hirestream.application.screening;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Starts screening after the apply transaction commits, on a background thread, so the candidate
 * gets their response at once and a slow or failing AI call never breaks applying.
 */
@Component
@RequiredArgsConstructor
class ScreeningTrigger {

    private final ScreeningService screeningService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(ApplicationSubmitted event) {
        screeningService.screenQuietly(event.applicationId());
    }
}
