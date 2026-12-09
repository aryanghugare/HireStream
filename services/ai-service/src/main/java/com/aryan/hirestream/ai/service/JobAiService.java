package com.aryan.hirestream.ai.service;

import com.aryan.hirestream.ai.client.RemoteLookups;
import com.aryan.hirestream.ai.dto.AiText;
import com.aryan.hirestream.ai.dto.JobAiDtos.*;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.gemini.GenerationOptions;
import com.aryan.hirestream.ai.prompt.PromptText;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static com.aryan.hirestream.ai.service.Results.list;
import static com.aryan.hirestream.ai.service.ResumeAiService.orDefault;

/** Help writing job posts (employers) and cover letters (candidates). */
@Service
@RequiredArgsConstructor
public class JobAiService {

    static final String SYSTEM = """
            You are a senior recruiter who writes clear, inclusive, bias-free job posts and applications.
            No gendered words, no age hints, no "rockstar/ninja" language, no invented company facts.
            When asked for JSON, reply with JSON only.
            """;

    private final GeminiClient gemini;
    private final RemoteLookups remote;
    private final Clock clock;

    public AiText description(JobDescriptionRequest req) {
        String prompt = """
                Write a job description.

                Title: %s
                Required skills: %s
                Experience level: %s
                Job type: %s
                Work mode: %s
                Category: %s
                Extra context from the employer: %s

                Markdown with exactly these sections:
                ## About the Role (2-3 sentences)
                ## What You'll Do (5-6 bullets)
                ## What We're Looking For (5-6 bullets)
                ## Nice to Have (2-3 bullets)
                Do not invent a company name, salary or benefits.
                """.formatted(req.title(), joinOr(req.skills()), orNot(req.experienceLevel()), orNot(req.jobType()),
                orNot(req.workMode()), orDefault(req.category(), "not specified"), orDefault(req.additionalContext(), "none"));
        return AiText.of(gemini.generateText("job.description", SYSTEM, prompt, GenerationOptions.of(0.7, 1200)));
    }

    public JobSuggestions suggestions(JobSuggestionsRequest req) {
        String prompt = """
                Suggest content for a job post form.

                Title: %s
                Category: %s
                Description so far: %s

                Return JSON:
                {"requirements": ["5 bullets"], "responsibilities": ["6 bullets, each starting with an action verb"],
                 "benefits": ["6 bullets: pay, health, growth, flexibility, culture"],
                 "skills": ["8-10 specific skill names"], "tags": ["8-10 short tags, 1-3 words"]}
                Keep each bullet under 15 words.
                """.formatted(req.title(), orDefault(req.category(), "not specified"), orDefault(req.description(), "none yet"));
        JobSuggestions r = gemini.generateJson("job.suggestions", SYSTEM, prompt, JobSuggestions.class, GenerationOptions.of(0.6, 1200));
        return new JobSuggestions(list(r.requirements()), list(r.responsibilities()), list(r.benefits()),
                list(r.skills()), list(r.tags()));
    }

    public SalaryRange salaryRange(SalaryRangeRequest req) {
        String currency = orDefault(req.currency(), "INR").toUpperCase();
        String prompt = """
                Estimate a realistic yearly salary range for this role.

                Title: %s
                Skills: %s
                Experience level: %s
                Job type: %s
                Location: %s
                Currency: %s

                Return JSON:
                {"minSalary": number, "maxSalary": number, "currency": "%s", "period": "YEARLY",
                 "marketInsight": "1-2 sentences on what drives pay for this role"}
                Numbers only (no strings, no commas).
                """.formatted(req.title(), joinOr(req.skills()), orNot(req.experienceLevel()), orNot(req.jobType()),
                orDefault(req.location(), "India"), currency, currency);
        SalaryRange r = gemini.generateJson("job.salary", SYSTEM, prompt, SalaryRange.class, GenerationOptions.of(0.3, 400));
        Long min = r.minSalary(), max = r.maxSalary();
        if (min != null && max != null && min > max) {   // model swapped them
            Long t = min; min = max; max = t;
        }
        return new SalaryRange(min, max, currency, "YEARLY", r.marketInsight());
    }

    /** Uses the real job and the candidate's own resume (the reference took both as free text). */
    public AiText coverLetter(Long candidateId, CoverLetterRequest req) {
        ResumeResponse resume = remote.ownResume(candidateId, req.resumeId());
        JobResponse job = remote.openJob(req.jobId());
        String prompt = """
                Write a cover letter from this candidate for this job.

                Job (company: %s):
                %s
                Candidate resume:
                %s
                Extra notes from the candidate: %s

                Rules:
                - 3 short paragraphs, under 250 words, first person
                - Connect 2-3 real experiences or skills from the resume to the job; never invent any
                - No greeting line, no signature, no name, no date, no placeholders like [Company]
                - Plain text
                """.formatted(orDefault(job.companyName(), "not given"), PromptText.job(job),
                PromptText.resume(resume, LocalDate.now(clock)), orDefault(req.notes(), "none"));
        return AiText.of(gemini.generateText("application.cover-letter", SYSTEM, prompt, GenerationOptions.of(0.7, 700)));
    }

    private static String joinOr(List<String> items) {
        return items == null || items.isEmpty() ? "not specified" : String.join(", ", items);
    }

    private static String orNot(Object o) {
        return o == null ? "not specified" : o.toString();
    }
}
