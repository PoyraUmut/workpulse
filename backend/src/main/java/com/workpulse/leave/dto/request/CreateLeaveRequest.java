package com.workpulse.leave.dto.request;

import com.workpulse.leave.enums.LeaveType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateLeaveRequest(

        @NotNull(message = "Employee id is required.")
        UUID employeeId,

        @NotNull(message = "Leave type is required.")
        LeaveType leaveType,

        @NotNull(message = "Start date is required.")
        @FutureOrPresent(message = "Start date cannot be in the past.")
        LocalDate startDate,

        @NotNull(message = "End date is required.")
        @FutureOrPresent(message = "End date cannot be in the past.")
        LocalDate endDate,

        @Size(
                max = 500,
                message = "Reason cannot exceed 500 characters."
        )
        String reason

) {
}