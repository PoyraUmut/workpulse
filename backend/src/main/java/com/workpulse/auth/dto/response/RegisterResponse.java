package com.workpulse.auth.dto.response;

import com.workpulse.auth.enums.UserRole;

import java.time.LocalDateTime;
import java.util.UUID;

public record RegisterResponse(

        UUID id,
        String email,
        UserRole role,
        boolean enabled,
        UUID organizationId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}