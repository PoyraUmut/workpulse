package com.workpulse.attendance.controller;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse checkIn(@Valid @RequestBody CheckInRequest request) {

        return attendanceService.checkIn(request);
    }

    @PostMapping("/check-out")
    public AttendanceResponse checkOut(@Valid @RequestBody CheckOutRequest request) {

        return attendanceService.checkOut(request);
    }

    @GetMapping
    public Page<AttendanceResponse> findAll(Pageable pageable) {

        return attendanceService.findAll(pageable);
    }
}