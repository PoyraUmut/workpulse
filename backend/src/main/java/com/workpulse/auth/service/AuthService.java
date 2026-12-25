package com.workpulse.auth.service;

import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    LoginResponse verifyMfa(String challengeToken, String code);

    LoginResponse refresh(String refreshToken);

    void logout();
}
