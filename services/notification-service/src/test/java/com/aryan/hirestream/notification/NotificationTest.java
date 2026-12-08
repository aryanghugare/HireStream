package com.aryan.hirestream.notification;

import com.aryan.hirestream.common.enums.ApplicationStatus;
import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static com.aryan.hirestream.common.enums.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationTest {

    private final JsonMapper json = JsonMapper.builder().findAndAddModules().build();
    private final EmailComposer composer = new EmailComposer();
    private JavaMailSender mail;
    private StatusChangeListener listener;

    @BeforeEach
    void setUp() {
        mail = mock(JavaMailSender.class);
        listener = new StatusChangeListener(json, composer, mail, "no-reply@test");
    }

    private static ApplicationStatusChangedEvent event(String id, ApplicationStatus from, ApplicationStatus to, String msg) {
        return new ApplicationStatusChangedEvent(id, 1L, 7L, "neha@example.com", "Neha", 3L, "Java Developer",
                "Acme", from, to, msg, Instant.parse("2026-12-08T10:00:00Z"));
    }

    @Test
    void composesSubjectBodyAndEmployerMessage() {
        var email = composer.compose(event("e1", SHORTLISTED, INTERVIEW_SCHEDULED, "Friday 11am")).orElseThrow();
        assertThat(email.to()).isEqualTo("neha@example.com");
        assertThat(email.subject()).isEqualTo("Interview invitation: Java Developer at Acme");
        assertThat(email.body()).contains("Hi Neha").contains("Message from the employer:\nFriday 11am");
    }

    @Test
    void noEmailForPending() {
        assertThat(composer.compose(event("e1", null, PENDING, null))).isEmpty();
    }

    @Test
    void sendsOnceEvenIfTheEventArrivesTwice() {
        String payload = json.writeValueAsString(event("e1", PENDING, REVIEWING, null));
        listener.onMessage(payload);
        listener.onMessage(payload);

        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, times(1)).send(captor.capture());
        assertThat(captor.getValue().getTo()).containsExactly("neha@example.com");
        assertThat(captor.getValue().getFrom()).isEqualTo("no-reply@test");
    }

    @Test
    void failedSendIsRethrownAndRetriedLater() {
        String payload = json.writeValueAsString(event("e2", PENDING, REJECTED, null));
        doThrow(new MailSendException("smtp down")).doNothing().when(mail).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> listener.onMessage(payload)).isInstanceOf(MailSendException.class);
        listener.onMessage(payload);   // the retry is not treated as a duplicate
        verify(mail, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void malformedMessageFailsWithJacksonException() {
        assertThatThrownBy(() -> listener.onMessage("not json")).isInstanceOf(JacksonException.class);
        verifyNoInteractions(mail);
    }
}
