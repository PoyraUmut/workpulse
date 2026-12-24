package com.workpulse.attendance.service;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AttendanceService {

    AttendanceResponse checkIn(CheckInRequest request);

    AttendanceResponse checkOut(CheckOutRequest request);

    AttendanceResponse checkInForCurrentEmployee();

    AttendanceResponse checkOutForCurrentEmployee();

    AttendanceResponse startBreakForCurrentEmployee();

    AttendanceResponse endBreakForCurrentEmployee();

    Page<AttendanceResponse> findAll(Pageable pageable);

    Page<AttendanceResponse> findForCurrentEmployee(Pageable pageable);
}