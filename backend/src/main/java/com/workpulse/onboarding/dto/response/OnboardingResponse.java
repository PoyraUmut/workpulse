package com.workpulse.onboarding.dto.response;

import java.util.UUID;

public record OnboardingResponse(

        UUID organizationId,
        UUID userId,
        String token

) {
}
