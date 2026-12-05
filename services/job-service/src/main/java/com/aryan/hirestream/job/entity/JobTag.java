package com.aryan.hirestream.job.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Free labels like "urgent", "visa-sponsorship", "remote-friendly". */
@Entity
@Table(name = "job_tags")
@Getter
@Setter
@NoArgsConstructor
public class JobTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String name;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;
}
