package com.aryan.hirestream.application.screening;

import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Longer read timeout than other clients (a Gemini call can take several seconds): see application-service.yml. */
@FeignClient(name = "ai-service", path = "/internal/ai")
public interface AiClient {

    @PostMapping("/screening")
    AiScreeningResult screen(@RequestBody AiScreeningRequest request);
}
