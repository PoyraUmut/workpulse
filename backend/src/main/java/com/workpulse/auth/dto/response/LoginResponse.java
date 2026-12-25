package com.workpulse.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record LoginResponse(
        String accessToken,
        String tokenType,
        @JsonIgnore String refreshToken
) {
}
