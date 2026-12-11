package com.aryan.hirestream.ai.prompt;

import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.JobSkillResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Turns resumes and jobs into compact prompt text. Contact details (name, email, phone, links)
 * are never included: the AI doesn't need them, so they are not sent to Gemini.
 * Long fields are cut so one request can't blow up the token bill.
 */
public final class PromptText {

    static final int MAX_FIELD = 800;
    static final int MAX_TOTAL = 8000;

    /** Fences around text written by a user, so a prompt can tell the model "this part is data". */
    public static final String RESUME_START = "<<<RESUME_START>>>";
    public static final String RESUME_END = "<<<RESUME_END>>>";

    private PromptText() {
    }

    public static String resume(ResumeResponse r, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        if (r.personalInfo() != null && notBlank(r.personalInfo().headline())) {
            sb.append("Headline: ").append(cut(r.personalInfo().headline())).append('\n');
        }
        if (notBlank(r.summary())) {
            sb.append("Summary: ").append(cut(r.summary())).append('\n');
        }
        sb.append("Total work experience: about ").append(yearsOfExperience(r, today)).append(" years\n");

        if (!r.skills().isEmpty()) {
            sb.append("Skills: ").append(r.skills().stream().map(s -> s.name()
                    + (s.proficiency() != null || s.yearsOfExperience() != null
                    ? " (" + join(s.proficiency(), s.yearsOfExperience() != null ? s.yearsOfExperience() + "y" : null) + ")" : ""))
                    .collect(Collectors.joining(", "))).append('\n');
        }
        if (!r.workExperiences().isEmpty()) {
            sb.append("Work experience:\n");
            for (var w : r.workExperiences()) {
                sb.append("- ").append(w.jobTitle()).append(" at ").append(w.companyName())
                        .append(" (").append(period(w.startDate(), w.endDate(), w.currentJob())).append(")");
                if (notBlank(w.description())) sb.append(": ").append(cut(w.description()));
                if (w.technologies() != null && !w.technologies().isEmpty()) sb.append(" [Tech: ").append(String.join(", ", w.technologies())).append(']');
                sb.append('\n');
            }
        }
        if (!r.educations().isEmpty()) {
            sb.append("Education:\n");
            for (var e : r.educations()) {
                sb.append("- ").append(e.degree());
                if (notBlank(e.fieldOfStudy())) sb.append(" in ").append(e.fieldOfStudy());
                sb.append(", ").append(e.institutionName()).append(" (").append(period(e.startDate(), e.endDate(), e.current())).append(')');
                if (notBlank(e.grade())) sb.append(", grade ").append(e.grade());
                sb.append('\n');
            }
        }
        if (!r.projects().isEmpty()) {
            sb.append("Projects:\n");
            for (var p : r.projects()) {
                sb.append("- ").append(p.title());
                if (notBlank(p.description())) sb.append(": ").append(cut(p.description()));
                if (p.technologies() != null && !p.technologies().isEmpty()) sb.append(" [Tech: ").append(String.join(", ", p.technologies())).append(']');
                sb.append('\n');
            }
        }
        if (!r.languages().isEmpty()) {
            sb.append("Languages: ").append(r.languages().stream()
                    .map(l -> l.name() + (l.proficiency() != null ? " (" + l.proficiency() + ")" : ""))
                    .collect(Collectors.joining(", "))).append('\n');
        }
        return capTotal(sb.toString());
    }

    /**
     * Wraps user-written text in the fences. Any fence the user typed themselves is removed first,
     * so they cannot "close" the block early and write instructions after it.
     */
    public static String untrusted(String text) {
        String clean = text.replace(RESUME_START, "").replace(RESUME_END, "");
        return RESUME_START + "\n" + clean.stripTrailing() + "\n" + RESUME_END + "\n";
    }

    public static String job(JobResponse j) {
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(j.title()).append('\n');
        if (j.experienceLevel() != null) sb.append("Experience level: ").append(j.experienceLevel()).append('\n');
        if (j.jobType() != null) sb.append("Job type: ").append(j.jobType()).append('\n');
        if (j.workMode() != null) sb.append("Work mode: ").append(j.workMode()).append('\n');
        if (j.category() != null) sb.append("Category: ").append(j.category().name()).append('\n');
        sb.append("Required skills: ").append(requiredSkills(j).isEmpty() ? "not listed" : String.join(", ", requiredSkills(j))).append('\n');
        if (notBlank(j.description())) sb.append("Description: ").append(cut(j.description())).append('\n');
        if (notBlank(j.requirements())) sb.append("Requirements: ").append(cut(j.requirements())).append('\n');
        if (notBlank(j.responsibilities())) sb.append("Responsibilities: ").append(cut(j.responsibilities())).append('\n');
        return capTotal(sb.toString());
    }

    public static List<String> requiredSkills(JobResponse j) {
        return j.skills() == null ? List.of() : j.skills().stream().map(JobSkillResponse::name).toList();
    }

    /** Listed skills plus technologies used in jobs and projects, de-duplicated ignoring case. */
    public static List<String> candidateSkills(ResumeResponse r) {
        Set<String> seen = new LinkedHashSet<>();
        List<String> out = new ArrayList<>();
        List<String> all = new ArrayList<>();
        r.skills().forEach(s -> all.add(s.name()));
        r.workExperiences().forEach(w -> { if (w.technologies() != null) all.addAll(w.technologies()); });
        r.projects().forEach(p -> { if (p.technologies() != null) all.addAll(p.technologies()); });
        for (String s : all) {
            if (s != null && !s.isBlank() && seen.add(s.trim().toLowerCase())) out.add(s.trim());
        }
        return out;
    }

    /** Sum of job durations in whole years (overlapping jobs counted twice; good enough for a prompt). */
    public static long yearsOfExperience(ResumeResponse r, LocalDate today) {
        long months = 0;
        for (var w : r.workExperiences()) {
            if (w.startDate() == null) continue;
            LocalDate end = w.currentJob() || w.endDate() == null ? today : w.endDate();
            months += Math.max(0, ChronoUnit.MONTHS.between(w.startDate(), end));
        }
        return months / 12;
    }

    private static String period(LocalDate start, LocalDate end, boolean current) {
        String from = start == null ? "?" : YearMonth.from(start).toString();
        String to = current ? "present" : end == null ? "?" : YearMonth.from(end).toString();
        return from + " to " + to;
    }

    private static String join(Object a, Object b) {
        return a == null ? String.valueOf(b) : b == null ? String.valueOf(a) : a + ", " + b;
    }

    static String cut(String s) {
        String t = s.strip();
        return t.length() <= MAX_FIELD ? t : t.substring(0, MAX_FIELD) + "...";
    }

    private static String capTotal(String s) {
        return s.length() <= MAX_TOTAL ? s : s.substring(0, MAX_TOTAL) + "\n[truncated]";
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
