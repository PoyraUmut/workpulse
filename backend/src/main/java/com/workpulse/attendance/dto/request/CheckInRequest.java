package com.workpulse.attendance.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CheckInRequest(

        @NotNull(message = "Employee id is required.")
        UUID employeeId

) {
}