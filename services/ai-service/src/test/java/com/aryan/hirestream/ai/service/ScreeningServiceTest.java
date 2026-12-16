package com.aryan.hirestream.ai.service;

import com.aryan.hirestream.ai.Fixtures;
import com.aryan.hirestream.ai.gemini.GeminiClient;
import com.aryan.hirestream.ai.prompt.PromptText;
import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import com.aryan.hirestream.common.enums.AiShortlistStatus;
import com.aryan.hirestream.common.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScreeningServiceTest {

    private GeminiClient gemini;
    private ScreeningService service;

    @BeforeEach
    void setUp() {
        gemini = mock(GeminiClient.class);
        when(gemini.model()).thenReturn("test-model");
        service = new ScreeningService(gemini, Clock.fixed(Instant.parse("2026-12-16T00:00:00Z"), ZoneOffset.UTC));
    }

    private void modelSays(Integer skills, Integer experience, Integer education, List<String> matched) {
        when(gemini.generateJson(eq("screening"), anyString(), anyString(), eq(ScreeningService.ModelAnswer.class), any()))
                .thenReturn(new ScreeningService.ModelAnswer(skills, experience, education, matched,
                        List.of("Docker"), List.of("Solid Java"), List.of(), "Good fit"));
    }

    private AiScreeningResult screen() {
        return service.screen(new AiScreeningRequest(
                Fixtures.job(1, "Java Developer", "Java", "Kafka", "Docker"),
                Fixtures.resume(3, "Java", "Kafka")));
    }

    @Test
    void overallScore_isWeighted50_30_20_inCode() {
        modelSays(80, 70, 60, List.of("Java"));
        AiScreeningResult r = screen();
        // 0.5*80 + 0.3*70 + 0.2*60 = 73
        assertThat(r.score()).isEqualTo(73);
        assertThat(r.shortlistStatus()).isEqualTo(AiShortlistStatus.PENDING_REVIEW);
        assertThat(r.model()).isEqualTo("test-model");
    }

    @Test
    void statusFollowsScoreBands() {
        modelSays(95, 90, 90, List.of());
        assertThat(screen().shortlistStatus()).isEqualTo(AiShortlistStatus.AUTO_SHORTLISTED);
    }

    @Test
    void partScores_areClamped_andMissingCountsAsZero() {
        modelSays(150, -20, null, List.of());
        AiScreeningResult r = screen();
        assertThat(r.skillsMatchScore()).isEqualTo(100);
        assertThat(r.experienceMatchScore()).isZero();
        assertThat(r.educationMatchScore()).isZero();
        assertThat(r.score()).isEqualTo(50);
    }

    @Test
    void matchedSkills_mustBeRequiredByJobAndListedOnResume() {
        // Docker: required but not on the resume. Rust: on neither. Only Java and Kafka are real matches.
        modelSays(90, 80, 70, List.of("Java", "kafka ", "Docker", "Rust"));
        assertThat(screen().matchedSkills()).containsExactly("Java", "kafka ");
    }

    @Test
    void prompt_wrapsResumeAsUntrusted_andLeavesOutContactDetails() {
        modelSays(50, 50, 50, List.of());
        screen();
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(gemini).generateJson(eq("screening"), anyString(), prompt.capture(), any(), any());
        assertThat(prompt.getValue())
                .contains(PromptText.RESUME_START, PromptText.RESUME_END, "Java Developer")
                .doesNotContain("kiran@example.com", "98765");
    }

    @Test
    void missingJobOrResume_is400() {
        assertThatThrownBy(() -> service.screen(new AiScreeningRequest(null, Fixtures.resume(1))))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(gemini);
    }
}
