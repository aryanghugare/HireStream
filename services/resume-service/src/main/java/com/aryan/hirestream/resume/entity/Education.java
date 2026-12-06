package com.aryan.hirestream.resume.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "educations", indexes = @Index(name = "idx_education_resume", columnList = "resume_id"))
@Getter
@Setter
@NoArgsConstructor
public class Education {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id")
    private Resume resume;

    @Column(nullable = false, length = 200)
    private String institutionName;

    @Column(nullable = false, length = 120)
    private String degree;

    @Column(length = 120)
    private String fieldOfStudy;

    /** Free text: "8.7 CGPA", "First class", "92%". */
    @Column(length = 40)
    private String grade;

    @Column(nullable = false)
    private LocalDate startDate;

    /** Null while studying (current = true). */
    private LocalDate endDate;

    private boolean current;

    @Column(columnDefinition = "text")
    private String description;

    private int displayOrder;
}
