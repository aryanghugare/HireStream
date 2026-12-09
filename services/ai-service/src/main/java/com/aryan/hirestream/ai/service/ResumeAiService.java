package com.aryan.hirestream.ai.service;

import com.aryan.hirestream.ai.client.RemoteLookups;
import com.aryan.hirestream.ai.dto.AiText;
import com.aryan.hirestream.ai.dto.ResumeAiDtos.*;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.gemini.GenerationOptions;
import com.aryan.hirestream.ai.prompt.PromptText;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

import static com.aryan.hirestream.ai.service.Results.list;
import static com.aryan.hirestream.ai.service.Results.score;

/** Resume help for job seekers. Resumes are read from resume-service, so only the caller's own can be used. */
@Service
@RequiredArgsConstructor
public class ResumeAiService {

    static final String SYSTEM = """
            You are a senior resume writer and career coach for the tech job market.
            Be specific and results-oriented. Never use filler like "hard-working", "team player" or "passionate".
            Base every statement only on the resume given; never invent employers, degrees, numbers or skills.
            When asked for JSON, reply with JSON only.
            """;

    private final GeminiClient gemini;
    private final RemoteLookups remote;
    private final Clock clock;

    public AiText summary(Long candidateId, ResumeRequest req) {
        ResumeResponse resume = remote.ownResume(candidateId, req.resumeId());
        String prompt = """
                Write a professional summary for the top of this resume.

                Target job title: %s

                Resume:
                %s

                Rules:
                - 3-4 sentences, under 80 words, no first-person "I" at the start
                - Open with seniority and area of expertise, then 2-3 concrete strengths, then the skills that matter for the target role
                - Plain text only, no markdown, no quotes around it
                """.formatted(orDefault(req.targetJobTitle(), "same as the current role"), resumeText(resume));
        return AiText.of(gemini.generateText("resume.summary", SYSTEM, prompt, GenerationOptions.of(0.7, 400)));
    }

    public BulletsResponse bullets(BulletsRequest req) {
        String prompt = """
                Turn this work experience into resume bullet points.

                Role: %s at %s
                What the candidate wrote: %s
                Achievements / numbers they mentioned: %s

                Rules:
                - 4-5 bullets, each under 20 words, each starting with a strong action verb
                - Use only numbers the candidate gave; do not invent metrics (write the impact in words instead)
                - Return JSON: {"bullets": ["...", "..."]}
                """.formatted(req.jobTitle(), orDefault(req.company(), "the company"), req.rawDescription(),
                orDefault(req.achievementsHint(), "none"));
        BulletsResponse r = gemini.generateJson("resume.bullets", SYSTEM, prompt, BulletsResponse.class, GenerationOptions.of(0.6, 600));
        return new BulletsResponse(list(r.bullets()));
    }

    public ResumeReview review(Long candidateId, ResumeRequest req) {
        ResumeResponse resume = remote.ownResume(candidateId, req.resumeId());
        String prompt = """
                Review this resume and suggest specific improvements.

                Target job title: %s

                Resume:
                %s

                Return JSON:
                {"overallScore": 0-100,
                 "improvements": [{"section": "Summary|Experience|Skills|Education|Projects|General", "issue": "...", "suggestion": "...", "priority": "HIGH|MEDIUM|LOW"}],
                 "strengths": ["..."],
                 "summary": "2 sentences"}
                Give 4-6 improvements, highest priority first. Name the actual section or skill each time.
                """.formatted(orDefault(req.targetJobTitle(), "not specified"), resumeText(resume));
        ResumeReview r = gemini.generateJson("resume.review", SYSTEM, prompt, ResumeReview.class, GenerationOptions.of(0.3, 1500));
        return new ResumeReview(score(r.overallScore()), list(r.improvements()), list(r.strengths()), r.summary());
    }

    public CareerFeedback careerFeedback(Long candidateId, ResumeRequest req) {
        ResumeResponse resume = remote.ownResume(candidateId, req.resumeId());
        String prompt = """
                Give honest career feedback on this resume.

                Target job title: %s

                Resume:
                %s

                Return JSON:
                {"profileStrength": 0-100,
                 "shortlistingIssues": ["3-5 reasons a recruiter might skip this resume"],
                 "improvements": [{"area": "Skills|Summary|Experience|Education|Projects|General", "issue": "...", "action": "...", "priority": "HIGH|MEDIUM|LOW"}],
                 "targetJobs": [{"jobTitle": "...", "reason": "...", "skillMatch": "HIGH|MEDIUM|LOW"}],
                 "overallSummary": "2-3 encouraging but honest sentences"}
                Give 4-6 improvements (highest priority first) and 3-5 realistic target jobs for the current level.
                """.formatted(orDefault(req.targetJobTitle(), "not specified"), resumeText(resume));
        CareerFeedback r = gemini.generateJson("resume.career", SYSTEM, prompt, CareerFeedback.class, GenerationOptions.of(0.3, 2000));
        return new CareerFeedback(score(r.profileStrength()), list(r.shortlistingIssues()), list(r.improvements()),
                list(r.targetJobs()), r.overallSummary());
    }

    /** Compares the candidate's real skills with the job's real required skills (both read from the services). */
    public SkillsGap skillsGap(Long candidateId, SkillsGapRequest req) {
        ResumeResponse resume = remote.ownResume(candidateId, req.resumeId());
        JobResponse job = remote.openJob(req.jobId());
        String prompt = """
                Compare the candidate's skills with what this job needs.

                Job:
                %s
                Candidate skills (listed skills plus technologies used in jobs and projects): %s

                Return JSON:
                {"matchedSkills": ["required skills the candidate has"],
                 "missingSkills": ["required skills the candidate lacks"],
                 "partialMatch": ["required skills where the candidate has something related, e.g. MySQL for PostgreSQL"],
                 "prioritySkillsToLearn": ["top 3, most important first"],
                 "learningRecommendations": [{"skill": "...", "why": "...", "howToLearn": "..."}],
                 "overallReadiness": "READY|PARTIALLY_READY|NEEDS_DEVELOPMENT",
                 "summary": "2 sentences"}
                """.formatted(PromptText.job(job), String.join(", ", PromptText.candidateSkills(resume)));
        SkillsGap r = gemini.generateJson("resume.skills-gap", SYSTEM, prompt, SkillsGap.class, GenerationOptions.of(0.3, 1500));
        return new SkillsGap(list(r.matchedSkills()), list(r.missingSkills()), list(r.partialMatch()),
                list(r.prioritySkillsToLearn()), list(r.learningRecommendations()), r.overallReadiness(), r.summary());
    }

    private String resumeText(ResumeResponse resume) {
        return PromptText.resume(resume, LocalDate.now(clock));
    }

    static String orDefault(String s, String fallback) {
        return s == null || s.isBlank() ? fallback : s.strip();
    }
}
