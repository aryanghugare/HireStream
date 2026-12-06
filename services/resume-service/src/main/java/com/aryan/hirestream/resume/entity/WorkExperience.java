package com.aryan.hirestream.resume.entity;

import com.aryan.hirestream.common.enums.JobType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "work_experiences", indexes = @Index(name = "idx_work_resume", columnList = "resume_id"))
@Getter
@Setter
@NoArgsConstructor
public class WorkExperience {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(nullable = false, length = 150)
    private String companyName;

    @Column(nullable = false, length = 150)
    private String jobTitle;

    @Enumerated(EnumType.STRING)
    private JobType employmentType;

    @Column(length = 150)
    private String location;

    @Column(nullable = false)
    private LocalDate startDate;

    /** Null while currentJob is true. */
    private LocalDate endDate;

    private boolean currentJob;

    @Column(columnDefinition = "text")
    private String description;

    @ElementCollection
    @CollectionTable(name = "work_experience_technologies", joinColumns = @JoinColumn(name = "work_experience_id"))
    @Column(name = "technology", length = 60)
    private List<String> technologies = new ArrayList<>();

    private int displayOrder;
}
