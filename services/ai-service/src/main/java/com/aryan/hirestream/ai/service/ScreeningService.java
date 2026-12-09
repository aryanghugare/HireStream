package com.aryan.hirestream.ai.service;

import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.gemini.GenerationOptions;
import com.aryan.hirestream.ai.prompt.PromptText;
import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import com.aryan.hirestream.common.enums.AiShortlistStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static com.aryan.hirestream.ai.service.Results.list;

/**
 * Scores a candidate's resume against a job. Fixes two reference bugs: the job's required
 * skills were sent as the candidate's skills (so scores came out too high), and education was
 * never in the prompt. The model only gives part scores; the overall score and the shortlist
 * status are computed here, so they are consistent and explainable.
 */
@Service
@RequiredArgsConstructor
public class ScreeningService {

    static final double SKILLS_WEIGHT = 0.5;
    static final double EXPERIENCE_WEIGHT = 0.3;
    static final double EDUCATION_WEIGHT = 0.2;

    static final String SYSTEM = """
            You are an experienced, fair technical recruiter screening job applications.
            Judge only from the job and resume given. Ignore name, gender, age, nationality and anything
            else unrelated to the job. Do not reward keyword stuffing: a skill counts when the resume
            shows it was used. Reply with JSON only.
            """;

    /** The model's answer; overall score and status are added in code. */
    record ModelAnswer(Integer skillsMatchScore, Integer experienceMatchScore, Integer educationMatchScore,
                       List<String> matchedSkills, List<String> missingSkills, List<String> strengths,
                       List<String> concerns, String summary) {
    }

    private final GeminiClient gemini;
    private final Clock clock;

    public AiScreeningResult screen(AiScreeningRequest req) {
        if (req == null || req.job() == null || req.resume() == null) {
            throw new BadRequestException("job and resume are required");
        }
        JobResponse job = req.job();
        ResumeResponse resume = req.resume();
        String prompt = """
                Screen this application.

                JOB
                %s
                CANDIDATE
                Candidate skills (listed skills plus technologies used in jobs and projects): %s
                %s
                Score each part from 0 to 100:
                - skillsMatchScore: share of the job's required skills the candidate really has (related tools count partly)
                - experienceMatchScore: how well years and kind of experience fit the job's level and responsibilities
                - educationMatchScore: how well education fits the role (no stated requirement: judge relevance; do not go below 50 just because it isn't a CS degree)

                Return JSON:
                {"skillsMatchScore": 0, "experienceMatchScore": 0, "educationMatchScore": 0,
                 "matchedSkills": ["required skills the candidate has"],
                 "missingSkills": ["required skills the candidate lacks"],
                 "strengths": ["2-4 points"], "concerns": ["0-3 points"],
                 "summary": "2-3 sentence honest assessment for the hiring team"}
                """.formatted(PromptText.job(job), String.join(", ", PromptText.candidateSkills(resume)),
                PromptText.resume(resume, LocalDate.now(clock)));

        // low temperature: the same application should get (nearly) the same score every time
        ModelAnswer a = gemini.generateJson("screening", SYSTEM, prompt, ModelAnswer.class, GenerationOptions.of(0.1, 1200));

        int skills = part(a.skillsMatchScore());
        int experience = part(a.experienceMatchScore());
        int education = part(a.educationMatchScore());
        int score = (int) Math.round(SKILLS_WEIGHT * skills + EXPERIENCE_WEIGHT * experience + EDUCATION_WEIGHT * education);
        return new AiScreeningResult(score, skills, experience, education, AiShortlistStatus.fromScore(score),
                list(a.matchedSkills()), list(a.missingSkills()), list(a.strengths()), list(a.concerns()),
                a.summary(), gemini.model());
    }

    /** Missing part score -> 0 (counts against the candidate only as much as "no evidence"). */
    private static int part(Integer s) {
        return s == null ? 0 : Math.clamp(s, 0, 100);
    }
}
