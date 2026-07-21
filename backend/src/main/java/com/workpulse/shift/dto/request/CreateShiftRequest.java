package com.workpulse.shift.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalTime;

public record CreateShiftRequest(

        @NotBlank(message = "Shift name is required.")
        String name,

        String description,

        @NotNull(message = "Start time is required.")
        LocalTime startTime,

        @NotNull(message = "End time is required.")
        LocalTime endTime,

        @NotNull(message = "Break minutes is required.")
        @PositiveOrZero(message = "Break minutes cannot be negative.")
        Integer breakMinutes

) {
}