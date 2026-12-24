package com.workpulse.attendance.dto.response;

import com.workpulse.attendance.enums.AttendanceCorrectionStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record AttendanceCorrectionResponse(
        UUID id,
        UUID attendanceId,
        UUID employeeId,
        String employeeName,
        LocalDateTime currentCheckIn,
        LocalDateTime currentCheckOut,
        LocalDateTime requestedCheckIn,
        LocalDateTime requestedCheckOut,
        String reason,
        AttendanceCorrectionStatus status,
        LocalDateTime decidedAt,
        String decisionNote
) {
}