package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.common.enums.AiShortlistStatus;

import java.time.Instant;
import java.util.List;

public record ScreeningResponse(
        Long applicationId,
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
        String model,
        Instant screenedAt
) {
    static ScreeningResponse from(ApplicationScreening s) {
        return new ScreeningResponse(s.getApplicationId(), s.getScore(), s.getSkillsMatchScore(),
                s.getExperienceMatchScore(), s.getEducationMatchScore(), s.getShortlistStatus(), s.getMatchedSkills(),
                s.getMissingSkills(), s.getStrengths(), s.getConcerns(), s.getSummary(), s.getModel(), s.getScreenedAt());
    }
}
