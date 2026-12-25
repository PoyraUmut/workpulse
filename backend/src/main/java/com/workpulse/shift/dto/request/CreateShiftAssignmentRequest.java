package com.workpulse.shift.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record CreateShiftAssignmentRequest(
        @NotNull UUID employeeId,
        @NotNull UUID shiftId,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        Set<DayOfWeek> repeatDays,
        LocalDate repeatUntil,
        Integer repeatDayOfMonth
) {
}