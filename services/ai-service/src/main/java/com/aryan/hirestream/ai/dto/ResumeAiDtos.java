package com.aryan.hirestream.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Requests and responses for /api/ai/resume. Input sizes are capped to keep token cost bounded. */
public final class ResumeAiDtos {

    private ResumeAiDtos() {
    }

    // ---------------- requests

    /** Work on one of the caller's own resumes. */
    public record ResumeRequest(@NotNull Long resumeId, @Size(max = 100) String targetJobTitle) {
    }

    public record BulletsRequest(@NotBlank @Size(max = 100) String jobTitle,
                                 @Size(max = 100) String company,
                                 @NotBlank @Size(max = 3000) String rawDescription,
                                 @Size(max = 500) String achievementsHint) {
    }

    public record SkillsGapRequest(@NotNull Long resumeId, @NotNull Long jobId) {
    }

    // ---------------- responses (also the JSON shapes Gemini is asked to return)

    public record BulletsResponse(List<String> bullets) {
    }

    public record ResumeReview(Integer overallScore, List<ReviewItem> improvements, List<String> strengths, String summary) {
    }

    public record ReviewItem(String section, String issue, String suggestion, String priority) {
    }

    public record CareerFeedback(Integer profileStrength, List<String> shortlistingIssues,
                                 List<CareerAction> improvements, List<TargetJob> targetJobs, String overallSummary) {
    }

    public record CareerAction(String area, String issue, String action, String priority) {
    }

    public record TargetJob(String jobTitle, String reason, String skillMatch) {
    }

    public record SkillsGap(List<String> matchedSkills, List<String> missingSkills, List<String> partialMatch,
                            List<String> prioritySkillsToLearn, List<LearningTip> learningRecommendations,
                            String overallReadiness, String summary) {
    }

    public record LearningTip(String skill, String why, String howToLearn) {
    }
}
