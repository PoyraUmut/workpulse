package com.workpulse.auth.dto.response;

public record MfaSetupResponse(
        String secret,
        String provisioningUri
) {
}
