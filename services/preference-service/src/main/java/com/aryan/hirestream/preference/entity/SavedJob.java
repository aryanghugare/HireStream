package com.aryan.hirestream.preference.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

/**
 * A job a candidate bookmarked. Title and company name are copied in when saved, so the list
 * still shows something useful if the job is later deleted or job-service is down.
 */
@Entity
@Table(name = "saved_jobs",
        uniqueConstraints = @UniqueConstraint(name = "uk_saved_job_candidate_job", columnNames = {"candidateId", "jobId"}),
        indexes = @Index(name = "idx_saved_job_candidate", columnList = "candidateId,savedAt"))
@Getter
@Setter
@NoArgsConstructor
public class SavedJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long candidateId;

    @Column(nullable = false)
    private Long jobId;

    // ---- snapshots taken when saved
    @Column(nullable = false, length = 150)
    private String jobTitle;

    @Column(length = 150)
    private String companyName;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant savedAt;
}
