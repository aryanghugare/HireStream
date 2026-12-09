package com.aryan.hirestream.common.dto;

import com.aryan.hirestream.common.enums.AiShortlistStatus;

import java.util.List;

/**
 * ai-service -> application-service. score = 50% skills + 30% experience + 20% education
 * (computed in code from the model's part scores); shortlistStatus comes from score.
 */
public record AiScreeningResult(
        int score,
        int skillsMatchScore,
        int experienceMatchScore,
        int educationMatchScore,
        AiShortlistStatus shortlistStatus,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> strengths,
        List<String> concerns,
        String summary,
        String model
) {
}
