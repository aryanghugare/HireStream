package com.aryan.hirestream.ai.matching;

import com.aryan.hirestream.ai.prompt.PromptText;
import com.aryan.hirestream.common.dto.JobResponse;
import com.aryan.hirestream.common.dto.ResumeResponse;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;

/** The text that is embedded for a job or a resume, and its hash (to skip unchanged ones). */
final class EmbeddingText {

    private EmbeddingText() {
    }

    /** Same job summary the screening prompt uses: title, level, type, mode, category, skills, description. */
    static String job(JobResponse job) {
        return PromptText.job(job);
    }

    /** Headline, summary, years, skills, experience and education; no contact details. */
    static String resume(ResumeResponse resume, LocalDate today) {
        return PromptText.resume(resume, today);
    }

    /** SHA-256 of model + size + text: a new embedding model also forces re-embedding. */
    static String hash(String model, int dimensions, String text) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update((model + "|" + dimensions + "|").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(sha.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
