package com.workpulse.shift.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShiftAssignmentResponse(
        UUID id,
        UUID employeeId,
        String employeeName,
        UUID shiftId,
        String shiftName,
        LocalDateTime startAt,
        LocalDateTime endAt,
        Integer breakMinutes,
        Boolean active
) {
}