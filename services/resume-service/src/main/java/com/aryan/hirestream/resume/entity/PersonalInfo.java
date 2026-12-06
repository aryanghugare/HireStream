package com.aryan.hirestream.resume.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Contact block at the top of a resume (stored as columns of the resumes table). */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class PersonalInfo {

    @Column(length = 60)
    private String firstName;

    @Column(length = 60)
    private String lastName;

    @Column(length = 150)
    private String headline;

    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String country;

    @Column(length = 300)
    private String linkedinUrl;

    @Column(length = 300)
    private String githubUrl;

    @Column(length = 300)
    private String portfolioUrl;
}
