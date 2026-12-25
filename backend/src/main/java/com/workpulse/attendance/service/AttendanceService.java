package com.workpulse.attendance.service;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.request.RecoverAttendanceRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AttendanceService {

    AttendanceResponse checkIn(CheckInRequest request);

    AttendanceResponse checkOut(CheckOutRequest request);

    AttendanceResponse checkInForCurrentEmployee();

    AttendanceResponse checkOutForCurrentEmployee();

    AttendanceResponse startBreakForCurrentEmployee();

    AttendanceResponse endBreakForCurrentEmployee();

    AttendanceResponse approveOvertime(UUID attendanceId);

    AttendanceResponse rejectOvertime(UUID attendanceId);

    AttendanceResponse recoverOpenAttendance(UUID attendanceId, RecoverAttendanceRequest request);

    Page<AttendanceResponse> findAll(Pageable pageable);

    Page<AttendanceResponse> findForCurrentEmployee(Pageable pageable);
}