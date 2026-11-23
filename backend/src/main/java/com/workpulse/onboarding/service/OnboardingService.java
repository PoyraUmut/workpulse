package com.workpulse.onboarding.service;

import com.workpulse.onboarding.dto.request.OnboardingRequest;
import com.workpulse.onboarding.dto.response.OnboardingResponse;

public interface OnboardingService {

    OnboardingResponse createWorkspace(OnboardingRequest request);
}
