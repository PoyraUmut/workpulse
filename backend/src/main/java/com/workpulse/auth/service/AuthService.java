package com.workpulse.auth.service;

import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.dto.request.RegisterRequest;
import com.workpulse.auth.dto.response.LoginResponse;
import com.workpulse.auth.dto.response.RegisterResponse;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

}