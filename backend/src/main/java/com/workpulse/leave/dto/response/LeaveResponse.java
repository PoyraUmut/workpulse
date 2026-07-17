package com.workpulse.leave.dto.response;

import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.enums.LeaveType;

import java.time.LocalDate;
import java.util.UUID;

public record LeaveResponse(

        UUID id,

        UUID employeeId,

        String employeeName,

        LeaveType leaveType,

        LocalDate startDate,

        LocalDate endDate,

        Integer totalDays,

        String reason,

        LeaveStatus status

) {
}