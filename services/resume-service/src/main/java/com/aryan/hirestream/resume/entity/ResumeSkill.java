package com.aryan.hirestream.resume.entity;

import com.aryan.hirestream.common.enums.ProficiencyLevel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A skill the candidate lists (free text, e.g. "Spring Boot"); one row per name per resume. */
@Entity
@Table(name = "resume_skills", indexes = @Index(name = "idx_skill_resume", columnList = "resume_id"))
@Getter
@Setter
@NoArgsConstructor
public class ResumeSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(nullable = false, length = 60)
    private String name;

    @Enumerated(EnumType.STRING)
    private ProficiencyLevel proficiency;

    private Integer yearsOfExperience;
}
