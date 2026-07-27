package com.workpulse.role.dto.response;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Builder
public record RoleResponse(

        UUID id,

        String name,

        String description,

        boolean systemRole,

        Set<PermissionSummary> permissions,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {

    @Builder
    public record PermissionSummary(

            UUID id,

            String name

    ) {
    }

}