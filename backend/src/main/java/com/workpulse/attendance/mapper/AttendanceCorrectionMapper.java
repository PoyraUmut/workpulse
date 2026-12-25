package com.workpulse.attendance.mapper;

import com.workpulse.attendance.dto.response.AttendanceCorrectionResponse;
import com.workpulse.attendance.entity.AttendanceCorrectionRequest;
import com.workpulse.employee.entity.Employee;

public final class AttendanceCorrectionMapper {

    private AttendanceCorrectionMapper() {
    }

    public static AttendanceCorrectionResponse toResponse(AttendanceCorrectionRequest request) {
        Employee employee = request.getEmployee();
        return new AttendanceCorrectionResponse(
                request.getId(),
                request.getAttendance().getId(),
                employee.getId(),
                employee.getFirstName() + " " + employee.getLastName(),
                request.getAttendance().getCheckIn(),
                request.getAttendance().getCheckOut(),
                request.getRequestedCheckIn(),
                request.getRequestedCheckOut(),
                request.getReason(),
                request.getStatus(),
                request.getDecidedAt(),
                request.getDecisionNote()
        );
    }
}