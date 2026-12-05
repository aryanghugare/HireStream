package com.aryan.hirestream.job.entity;

import com.aryan.hirestream.common.enums.SkillCategory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** e.g. "Java" (PROGRAMMING_LANGUAGE), "Spring Boot" (FRAMEWORK). A job requires many skills. */
@Entity
@Table(name = "job_skills")
@Getter
@Setter
@NoArgsConstructor
public class JobSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SkillCategory category = SkillCategory.OTHER;

    @Column(nullable = false)
    private boolean active = true;
}
