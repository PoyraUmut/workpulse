package com.workpulse.common.security;

import com.workpulse.auth.enums.UserRole;

import java.util.UUID;

public record TenantInfo(

        UUID userId,
        UUID organizationId,
        UserRole role,
        String email

) {
}