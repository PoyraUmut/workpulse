package com.workpulse.attendance.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CheckOutRequest(

        @NotNull
        UUID employeeId

) {
}