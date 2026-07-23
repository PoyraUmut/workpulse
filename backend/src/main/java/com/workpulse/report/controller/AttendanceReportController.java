package com.workpulse.report.controller;

import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.service.AttendanceReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/attendance")
@RequiredArgsConstructor
public class AttendanceReportController {

    private final AttendanceReportService attendanceReportService;

    @GetMapping("/summary")
    public AttendanceSummaryResponse getAttendanceSummary() {
        return attendanceReportService.getAttendanceSummary();
    }
}