package com.workpulse.permission.dto.response;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record PermissionResponse(

        UUID id,

        String name,

        String description,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}