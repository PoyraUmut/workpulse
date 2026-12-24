package com.workpulse.attendance.dto.response;

import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;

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

        OvertimeApprovalStatus overtimeApprovalStatus,

        UUID overtimeApprovedByUserId,

        LocalDateTime overtimeApprovedAt,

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