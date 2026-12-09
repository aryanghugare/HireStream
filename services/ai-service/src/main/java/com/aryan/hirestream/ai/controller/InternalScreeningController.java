package com.aryan.hirestream.ai.controller;

import com.aryan.hirestream.ai.service.ScreeningService;
import com.aryan.hirestream.common.dto.AiScreeningRequest;
import com.aryan.hirestream.common.dto.AiScreeningResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Service-to-service (application-service). Not routed by the gateway, so users can't run screening directly. */
@RestController
@RequestMapping("/internal/ai")
@RequiredArgsConstructor
public class InternalScreeningController {

    private final ScreeningService service;

    @PostMapping("/screening")
    public AiScreeningResult screen(@RequestBody AiScreeningRequest req) {
        return service.screen(req);
    }
}
