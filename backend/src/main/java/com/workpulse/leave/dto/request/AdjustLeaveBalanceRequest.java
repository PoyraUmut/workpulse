package com.workpulse.leave.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotZero;
import jakarta.validation.constraints.Size;

public record AdjustLeaveBalanceRequest(
        @NotNull
        @NotZero
        Integer daysDelta,
        @NotBlank
        @Size(max = 255)
        String reason
) {
}
