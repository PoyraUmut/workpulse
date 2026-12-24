package com.workpulse.attendance.dto.response;

import com.workpulse.attendance.enums.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record AttendanceResponse(

        UUID id,

        UUID employeeId,

        String employeeName,

        LocalDate workDate,

        LocalDateTime checkIn,

        LocalDateTime checkOut,

        Integer workingMinutes,

        Integer overtimeMinutes,

        LocalDateTime scheduledStartAt,

        LocalDateTime scheduledEndAt,

        Integer lateMinutes,

        Integer scheduledBreakMinutes,

        Integer actualBreakMinutes,

        LocalDateTime breakStartedAt,

        AttendanceStatus status,

        String notes

) {
}