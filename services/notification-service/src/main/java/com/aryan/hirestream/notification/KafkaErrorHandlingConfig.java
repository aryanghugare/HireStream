package com.aryan.hirestream.notification;

import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

/**
 * What happens when handling an event fails (e.g. SMTP server down):
 * retry 3 more times, 2s apart, then publish the event to the dead-letter topic {@value #DLT}
 * so it is kept for inspection / replay instead of being lost. Spring Boot plugs this bean
 * into the listener container automatically.
 * A message that is not valid JSON will never succeed, so it goes to the dead-letter topic straight away.
 */
@Configuration
@Slf4j
class KafkaErrorHandlingConfig {

    /** Spring Kafka's default dead-letter name: original topic + "-dlt". */
    static final String DLT = ApplicationStatusChangedEvent.TOPIC + "-dlt";

    @Bean
    CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
        DeadLetterPublishingRecoverer toDlt = new DeadLetterPublishingRecoverer(template);
        DefaultErrorHandler handler = new DefaultErrorHandler((record, ex) -> {
            log.error("Giving up on {} (key {}, offset {}) after retries, sending to {}: {}",
                    record.topic(), record.key(), record.offset(), DLT,
                    NestedExceptionUtils.getMostSpecificCause(ex).getMessage());
            toDlt.accept(record, ex);
        }, new FixedBackOff(2000L, 3));
        handler.addNotRetryableExceptions(JacksonException.class);
        return handler;
    }

    /** Same partition count as the main topic: a failed record goes to the same partition number. */
    @Bean
    NewTopic deadLetterTopic() {
        return TopicBuilder.name(DLT).partitions(3).replicas(1).build();
    }
}
