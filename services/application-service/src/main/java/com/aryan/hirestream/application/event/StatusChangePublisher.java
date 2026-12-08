package com.aryan.hirestream.application.event;

import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

/**
 * Sends status changes to Kafka, but only AFTER the database transaction commits:
 * a change that is rolled back never produces an email.
 *
 * <p>Delivery: the producer uses acks=all + idempotence + retries (config-repo). If Kafka is still
 * unreachable after the retries, the failure is logged at ERROR with the full event so it can be
 * replayed. (The reference swallowed the error with System.out.) Known limitation: no transactional
 * outbox, so an event can be lost if the service crashes right after the commit.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class StatusChangePublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(ApplicationStatusChangedEvent event) {
        String json = jsonMapper.writeValueAsString(event);
        try {
            // key = applicationId: all events of one application go to one partition, in order
            kafkaTemplate.send(ApplicationStatusChangedEvent.TOPIC, String.valueOf(event.applicationId()), json)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            failed(event, json, ex);
                        } else {
                            log.info("Published {} for application {} ({} -> {}) at offset {}",
                                    ApplicationStatusChangedEvent.TOPIC, event.applicationId(), event.oldStatus(),
                                    event.newStatus(), result.getRecordMetadata().offset());
                        }
                    });
        } catch (RuntimeException ex) {
            // send() itself can throw, e.g. no broker metadata within max.block.ms. The status change is
            // already committed, so never fail the request: log the event so it can be replayed.
            failed(event, json, ex);
        }
    }

    private static void failed(ApplicationStatusChangedEvent event, String json, Throwable ex) {
        log.error("Kafka publish FAILED for application {} ({} -> {}); event to replay: {}",
                event.applicationId(), event.oldStatus(), event.newStatus(), json, ex);
    }
}
