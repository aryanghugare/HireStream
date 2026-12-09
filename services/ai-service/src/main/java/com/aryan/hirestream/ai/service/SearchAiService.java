package com.aryan.hirestream.ai.service;

import com.aryan.hirestream.ai.dto.JobAiDtos.SearchCriteria;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.gemini.GenerationOptions;
import com.aryan.hirestream.common.enums.ExperienceLevel;
import com.aryan.hirestream.common.enums.JobType;
import com.aryan.hirestream.common.enums.WorkMode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.aryan.hirestream.ai.service.Results.list;

/**
 * "remote java jobs in pune above 10 lakh" -> filters for GET /api/jobs.
 * The allowed enum values in the prompt come from our own enums (the reference listed values
 * that don't exist in its ExperienceLevel), and the answer is checked against them again.
 */
@Service
@Slf4j
public class SearchAiService {

    static final String SYSTEM = """
            You turn job search sentences into structured filters. Use only the allowed values given.
            Leave a field null when the sentence doesn't mention or clearly imply it. Reply with JSON only.
            """;

    record ModelAnswer(String keyword, String city, String country, String workMode, String jobType,
                       String experienceLevel, BigDecimal minSalary, List<String> skills) {
    }

    private final GeminiClient gemini;

    public SearchAiService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public SearchCriteria parse(String query) {
        String prompt = """
                Search sentence: "%s"

                Allowed workMode: %s
                Allowed jobType: %s
                Allowed experienceLevel: %s (ENTRY_LEVEL = freshers/0-1 years, JUNIOR = 1-3, MID_LEVEL = 3-5, SENIOR_LEVEL = 5-8, LEAD = 8+)

                Return JSON:
                {"keyword": "main role or technology, short", "city": null, "country": null, "workMode": null,
                 "jobType": null, "experienceLevel": null, "minSalary": null, "skills": []}
                minSalary is a yearly amount as a plain number ("10 lakh" = 1000000, "15 LPA" = 1500000).
                "wfh" / "work from home" means REMOTE.
                """.formatted(query.replace('"', '\''), names(WorkMode.values()), names(JobType.values()),
                names(ExperienceLevel.values()));
        ModelAnswer a = gemini.generateJson("search.parse", SYSTEM, prompt, ModelAnswer.class, GenerationOptions.of(0.0, 300));

        WorkMode workMode = parseEnum(WorkMode.class, a.workMode());
        JobType jobType = parseEnum(JobType.class, a.jobType());
        ExperienceLevel level = parseEnum(ExperienceLevel.class, a.experienceLevel());
        BigDecimal minSalary = a.minSalary() != null && a.minSalary().signum() > 0 ? a.minSalary() : null;

        Map<String, String> params = new LinkedHashMap<>();
        putIfPresent(params, "keyword", a.keyword());
        putIfPresent(params, "city", a.city());
        putIfPresent(params, "country", a.country());
        putIfPresent(params, "workMode", workMode);
        putIfPresent(params, "jobType", jobType);
        putIfPresent(params, "experienceLevel", level);
        putIfPresent(params, "minSalary", minSalary == null ? null : minSalary.toPlainString());
        return new SearchCriteria(blankToNull(a.keyword()), blankToNull(a.city()), blankToNull(a.country()),
                workMode, jobType, level, minSalary, list(a.skills()), params);
    }

    /** "Full time" / "full-time" / "FULL_TIME" -> FULL_TIME; anything unknown -> null (dropped). */
    static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalised = value.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        try {
            return Enum.valueOf(type, normalised);
        } catch (IllegalArgumentException e) {
            log.debug("AI search returned unknown {} '{}', ignoring it", type.getSimpleName(), value);
            return null;
        }
    }

    private static String names(Enum<?>[] values) {
        return String.join(", ", Arrays.stream(values).map(Enum::name).toList());
    }

    private static void putIfPresent(Map<String, String> params, String key, Object value) {
        if (value != null && !value.toString().isBlank()) {
            params.put(key, value.toString().trim());
        }
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
