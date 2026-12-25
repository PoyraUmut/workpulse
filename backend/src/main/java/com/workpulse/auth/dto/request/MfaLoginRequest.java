package com.workpulse.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record MfaLoginRequest(
        @NotBlank(message = "MFA challenge token is required.")
        String challengeToken,
        @NotBlank(message = "Authenticator or recovery code is required.")
        String code
) {
}
