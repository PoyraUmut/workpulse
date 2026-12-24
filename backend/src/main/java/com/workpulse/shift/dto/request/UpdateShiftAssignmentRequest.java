package com.workpulse.shift.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public record UpdateShiftAssignmentRequest(
        @NotNull UUID shiftId,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt
) {
}
