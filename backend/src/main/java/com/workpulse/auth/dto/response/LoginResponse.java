package com.workpulse.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record LoginResponse(
        String accessToken,
        String tokenType,
        @JsonIgnore String refreshToken,
        boolean mfaRequired,
        String mfaChallengeToken,
        boolean mfaSetupRequired
) {
    public LoginResponse(String accessToken, String tokenType, String refreshToken) {
        this(accessToken, tokenType, refreshToken, false, null, false);
    }

    public static LoginResponse mfaChallenge(String challengeToken) {
        return new LoginResponse(null, null, null, true, challengeToken, false);
    }

    public static LoginResponse mfaSetup(String setupToken) {
        return new LoginResponse(setupToken, "Bearer", null, false, null, true);
    }
}
