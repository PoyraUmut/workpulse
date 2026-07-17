package com.workpulse.leave.dto.request;

import com.workpulse.leave.enums.LeaveType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateLeaveRequest(

        @NotNull
        UUID employeeId,

        @NotNull
        LeaveType leaveType,

        @NotNull
        @FutureOrPresent
        LocalDate startDate,

        @NotNull
        @FutureOrPresent
        LocalDate endDate,

        @Size(max = 500)
        String reason

) {
}