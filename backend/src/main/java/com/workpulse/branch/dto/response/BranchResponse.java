package com.workpulse.branch.dto.response;

import com.workpulse.branch.enums.BranchStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record BranchResponse(
        UUID id,
        String name,
        String address,
        String phone,
        BranchStatus status,
        UUID organizationId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
