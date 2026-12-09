package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.common.enums.AiShortlistStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

/** The latest AI screening of one application (re-screening overwrites it). */
@Entity
@Table(name = "application_screenings",
        uniqueConstraints = @UniqueConstraint(name = "uk_screening_application", columnNames = "applicationId"))
@Getter
@Setter
@NoArgsConstructor
public class ApplicationScreening {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long applicationId;

    @Column(nullable = false)
    private int score;

    private int skillsMatchScore;
    private int experienceMatchScore;
    private int educationMatchScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AiShortlistStatus shortlistStatus;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> matchedSkills;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> missingSkills;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> strengths;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> concerns;

    @Column(columnDefinition = "text")
    private String summary;

    /** Which Gemini model produced it (scores from different models aren't strictly comparable). */
    @Column(length = 60)
    private String model;

    @Column(nullable = false)
    private Instant screenedAt;
}
