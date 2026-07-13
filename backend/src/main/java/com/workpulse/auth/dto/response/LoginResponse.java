package com.workpulse.auth.dto.response;

public record LoginResponse(

        String accessToken,
        String tokenType

) {
}