package com.workpulse.attendance.mapper;

import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.employee.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class AttendanceMapper {

    private AttendanceMapper() {
    }

    public static Attendance toEntity(Employee employee) {

        Attendance attendance = new Attendance();

        attendance.setEmployee(employee);
        attendance.setWorkDate(LocalDate.now());
        attendance.setCheckIn(LocalDateTime.now());
        attendance.setStatus(AttendanceStatus.PRESENT);

        return attendance;
    }

    public static AttendanceResponse toResponse(Attendance attendance) {

        Employee employee = attendance.getEmployee();

        return new AttendanceResponse(
                attendance.getId(),
                employee.getId(),
                employee.getFirstName() + " " + employee.getLastName(),
                attendance.getWorkDate(),
                attendance.getCheckIn(),
                attendance.getCheckOut(),
                attendance.getWorkingMinutes(),
                attendance.getOvertimeMinutes(),
                attendance.getOvertimeApprovalStatus(),
                attendance.getOvertimeApprovedByUserId(),
                attendance.getOvertimeApprovedAt(),
                attendance.getScheduledStartAt(),
                attendance.getScheduledEndAt(),
                attendance.getLateMinutes(),
                attendance.getScheduledBreakMinutes(),
                attendance.getActualBreakMinutes(),
                attendance.getBreakStartedAt(),
                attendance.getStatus(),
                attendance.getNotes()
        );
    }
}