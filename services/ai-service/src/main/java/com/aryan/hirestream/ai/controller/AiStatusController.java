package com.aryan.hirestream.ai.controller;

import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lets the frontend hide AI buttons when no key is set. Replaces the reference's
 * GET /api/ai/{prompt}, which sent any text straight to Gemini (an open, unmetered prompt).
 */
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiStatusController {

    public record AiStatus(boolean enabled, String model) {
    }

    private final GeminiClient gemini;

    @GetMapping("/status")
    public ApiResponse<AiStatus> status() {
        return ApiResponse.ok(new AiStatus(gemini.isConfigured(), gemini.isConfigured() ? gemini.model() : null));
    }
}
