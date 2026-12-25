package com.workpulse.attendance.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record RecoverAttendanceRequest(
        @NotNull(message = "Check-out time is required.")
        LocalDateTime checkOutAt,
        LocalDateTime breakEndedAt
) {
}
