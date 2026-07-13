package com.workpulse.auth.service;

import com.workpulse.auth.dto.request.RegisterRequest;
import com.workpulse.auth.dto.response.RegisterResponse;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

}