package com.workpulse.organization.dto.response;

import com.workpulse.organization.enums.OrganizationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record OrganizationResponse(

        UUID id,

        String name,

        String email,

        String phone,

        String timezone,

        String currency,

        OrganizationStatus status,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}