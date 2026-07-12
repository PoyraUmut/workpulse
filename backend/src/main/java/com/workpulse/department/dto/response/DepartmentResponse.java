package com.workpulse.department.dto.response;

import com.workpulse.department.enums.DepartmentStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record DepartmentResponse(

        UUID id,
        String name,
        String description,
        DepartmentStatus status,
        UUID organizationId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt

) {
}