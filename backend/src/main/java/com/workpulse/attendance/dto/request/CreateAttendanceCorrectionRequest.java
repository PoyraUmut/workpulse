package com.workpulse.attendance.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateAttendanceCorrectionRequest(
        @NotNull UUID attendanceId,
        @NotNull LocalDateTime requestedCheckIn,
        @NotNull LocalDateTime requestedCheckOut,
        @NotBlank @Size(max = 500) String reason
) {
}