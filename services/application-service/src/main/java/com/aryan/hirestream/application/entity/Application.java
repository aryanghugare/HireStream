package com.aryan.hirestream.application.entity;

import com.aryan.hirestream.common.enums.AiShortlistStatus;
import com.aryan.hirestream.common.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * One candidate's application to one job. Job title, company name and candidate name/email are
 * copied in at apply time, so lists and Kafka events need no calls to other services
 * (the reference made 3 Feign calls before every event, and lost the event if any failed).
 */
@Entity
@Table(name = "applications",
        uniqueConstraints = @UniqueConstraint(name = "uk_application_candidate_job", columnNames = {"candidateId", "jobId"}),
        indexes = {
                @Index(name = "idx_application_candidate", columnList = "candidateId"),
                @Index(name = "idx_application_employer_job", columnList = "employerId,jobId")
        })
@Getter
@Setter
@NoArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long candidateId;

    @Column(nullable = false)
    private Long jobId;

    @Column(nullable = false)
    private Long companyId;

    /** Owner of the job: the only employer who may review this application. */
    @Column(nullable = false)
    private Long employerId;

    @Column(nullable = false)
    private Long resumeId;

    // ---- snapshots taken at apply time
    @Column(nullable = false, length = 150)
    private String jobTitle;

    @Column(length = 150)
    private String companyName;

    @Column(length = 120)
    private String candidateName;

    @Column(nullable = false)
    private String candidateEmail;

    /**
     * The resume as it was at apply time (JSON of ResumeResponse). Null only for applications made
     * before this column existed: those read the live resume instead.
     */
    @Column(columnDefinition = "text")
    private String resumeSnapshot;

    // ---- what the candidate sent
    @Column(columnDefinition = "text")
    private String coverLetter;

    @Column(precision = 12, scale = 2)
    private BigDecimal expectedSalary;

    private LocalDate availableFrom;

    // ---- state
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    private Instant statusChangedAt;

    /** Optional message from the employer with the last status change (shown to the candidate). */
    @Column(length = 1000)
    private String statusMessage;

    /** Employer's private bookmark. DB default so ddl-auto can add the column to a table that has rows. */
    @ColumnDefault("false")
    @Column(nullable = false)
    private boolean starred;

    // ---- latest AI screening (details in ApplicationScreening); here so lists can filter and sort by it
    private Integer aiScore;

    @Enumerated(EnumType.STRING)
    @ColumnDefault("'NOT_SCREENED'")
    @Column(nullable = false, length = 30)
    private AiShortlistStatus aiShortlistStatus = AiShortlistStatus.NOT_SCREENED;

    /** Failed AI screening runs so far; the background retry gives up after a few. */
    @ColumnDefault("0")
    @Column(nullable = false)
    private int aiScreeningAttempts;

    @Column(length = 500)
    private String withdrawnReason;

    private Instant withdrawnAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant appliedAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
