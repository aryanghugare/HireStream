package com.aryan.hirestream.resume.entity;

import com.aryan.hirestream.common.enums.ResumeTemplate;
import com.aryan.hirestream.common.enums.ResumeVisibility;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "resumes", indexes = @Index(name = "idx_resumes_candidate", columnList = "candidateId"))
@Getter
@Setter
@NoArgsConstructor
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Owner (job seeker user id from user-service). */
    @Column(nullable = false)
    private Long candidateId;

    /** e.g. "Backend resume", "Data science resume". */
    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "text")
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResumeTemplate template = ResumeTemplate.PROFESSIONAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResumeVisibility visibility = ResumeVisibility.PRIVATE;

    /** Random token for LINK_ONLY sharing; null for other visibilities (changing visibility revokes it). */
    @Column(unique = true, length = 36)
    private String shareToken;

    /** Exactly one active resume per candidate is the default (used when applying). */
    @Column(nullable = false)
    private boolean isDefault;

    /** Soft delete: applications may still reference this resume. */
    @Column(nullable = false)
    private boolean active = true;

    @Embedded
    private PersonalInfo personalInfo = new PersonalInfo();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;
}
