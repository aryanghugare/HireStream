package com.aryan.hirestream.notification;

import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Turns a status change into the email text. Empty = nothing to send. */
@Component
public class EmailComposer {

    public record Email(String to, String subject, String body) {
    }

    public Optional<Email> compose(ApplicationStatusChangedEvent e) {
        if (e.candidateEmail() == null || e.newStatus() == null) {
            return Optional.empty();
        }
        String job = e.jobTitle() + (e.companyName() == null ? "" : " at " + e.companyName());
        String headline = switch (e.newStatus()) {
            case REVIEWING -> "Your application for " + job + " is being reviewed.";
            case SHORTLISTED -> "Good news! You have been shortlisted for " + job + ".";
            case INTERVIEW_SCHEDULED -> "You have been invited to interview for " + job + ".";
            case HIRED -> "Congratulations! You have been selected for " + job + ".";
            case REJECTED -> "Thank you for applying to " + job
                    + ". After careful review, the employer has decided not to move forward with your application.";
            case WITHDRAWN -> "You have withdrawn your application for " + job + ".";
            case PENDING -> null;   // not a change anyone needs an email for
        };
        if (headline == null) {
            return Optional.empty();
        }
        StringBuilder body = new StringBuilder()
                .append("Hi ").append(e.candidateName() == null ? "there" : e.candidateName()).append(",\n\n")
                .append(headline).append("\n");
        if (e.message() != null && !e.message().isBlank()) {
            body.append("\nMessage from the employer:\n").append(e.message()).append("\n");
        }
        body.append("\nYou can follow all your applications in HireStream under \"My applications\".\n\n")
                .append("- The HireStream team");
        return Optional.of(new Email(e.candidateEmail(), subject(e, job), body.toString()));
    }

    private static String subject(ApplicationStatusChangedEvent e, String job) {
        return switch (e.newStatus()) {
            case HIRED -> "You're hired: " + job;
            case INTERVIEW_SCHEDULED -> "Interview invitation: " + job;
            case SHORTLISTED -> "You've been shortlisted: " + job;
            default -> "Application update: " + job;
        };
    }
}
