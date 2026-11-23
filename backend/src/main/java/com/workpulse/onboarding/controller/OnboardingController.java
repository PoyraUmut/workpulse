package com.workpulse.onboarding.controller;

import com.workpulse.onboarding.dto.request.OnboardingRequest;
import com.workpulse.onboarding.dto.response.OnboardingResponse;
import com.workpulse.onboarding.service.OnboardingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/onboarding")
@RequiredArgsConstructor
@Tag(
        name = "Onboarding",
        description = "Company onboarding endpoints"
)
public class OnboardingController {

    private final OnboardingService onboardingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create company workspace")
    public OnboardingResponse createWorkspace(
            @Valid @RequestBody OnboardingRequest request
    ) {
        return onboardingService.createWorkspace(request);
    }

}