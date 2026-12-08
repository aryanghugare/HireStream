package com.aryan.hirestream.notification;

import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Emails the candidate for each status change. Kafka delivers at least once, so an event can
 * arrive twice (e.g. after a rebalance): recently seen eventIds are skipped.
 * If sending throws, the error handler (KafkaErrorHandlingConfig) retries, then dead-letters it.
 */
@Component
@Slf4j
public class StatusChangeListener {

    private static final int REMEMBERED_EVENTS = 10_000;

    private final JsonMapper jsonMapper;
    private final EmailComposer composer;
    private final JavaMailSender mailSender;
    private final String from;

    /** Bounded memory of handled eventIds (oldest dropped). Not shared across restarts or instances. */
    private final Set<String> seen = Collections.newSetFromMap(Collections.synchronizedMap(
            new LinkedHashMap<>() {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > REMEMBERED_EVENTS;
                }
            }));

    public StatusChangeListener(JsonMapper jsonMapper, EmailComposer composer, JavaMailSender mailSender,
                                @Value("${hirestream.mail.from}") String from) {
        this.jsonMapper = jsonMapper;
        this.composer = composer;
        this.mailSender = mailSender;
        this.from = from;
    }

    @KafkaListener(topics = ApplicationStatusChangedEvent.TOPIC, groupId = "notification-service")
    public void onMessage(String json) {
        ApplicationStatusChangedEvent event = jsonMapper.readValue(json, ApplicationStatusChangedEvent.class);
        if (event.eventId() != null && seen.contains(event.eventId())) {
            log.info("Skipping duplicate event {}", event.eventId());
            return;
        }
        composer.compose(event).ifPresentOrElse(email -> {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(email.to());
            msg.setSubject(email.subject());
            msg.setText(email.body());
            mailSender.send(msg);   // throws on SMTP failure -> retried by the error handler
            log.info("Emailed {} about application {} ({} -> {})", email.to(), event.applicationId(),
                    event.oldStatus(), event.newStatus());
        }, () -> log.info("No email needed for application {} ({})", event.applicationId(), event.newStatus()));
        if (event.eventId() != null) {
            seen.add(event.eventId());   // only after success, so a failed send is retried
        }
    }
}
