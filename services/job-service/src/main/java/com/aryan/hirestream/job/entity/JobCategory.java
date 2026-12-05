package com.aryan.hirestream.job.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** e.g. "Software Engineering", "Design". Each job has one category. */
@Entity
@Table(name = "job_categories")
@Getter
@Setter
@NoArgsConstructor
public class JobCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @Column(length = 500)
    private String description;

    /** Inactive categories are hidden from users but kept for existing jobs. */
    @Column(nullable = false)
    private boolean active = true;
}
