package com.workpulse.attendance.mapper;

import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.employee.entity.Employee;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class AttendanceMapper {

    private AttendanceMapper() {
    }

    public static Attendance toEntity(Employee employee) {

        Attendance attendance = new Attendance();

        attendance.setEmployee(employee);
        attendance.setWorkDate(LocalDate.now());
        attendance.setCheckIn(LocalDateTime.now());
        attendance.setStatus(com.workpulse.attendance.enums.AttendanceStatus.PRESENT);

        return attendance;
    }

    public static AttendanceResponse toResponse(Attendance attendance) {

        return new AttendanceResponse(
                attendance.getId(),
                attendance.getEmployee().getId(),
                attendance.getEmployee().getFirstName() + " " + attendance.getEmployee().getLastName(),
                attendance.getWorkDate(),
                attendance.getCheckIn(),
                attendance.getCheckOut(),
                attendance.getWorkingMinutes(),
                attendance.getOvertimeMinutes(),
                attendance.getStatus(),
                attendance.getNotes()
        );
    }

}