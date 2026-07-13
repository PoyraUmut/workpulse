package com.workpulse.auth.dto.response;

import com.workpulse.auth.enums.UserRole;

import java.util.UUID;

public record LoginResponse(

        UUID id,
        String email,
        UserRole role,
        UUID organizationId

) {
}