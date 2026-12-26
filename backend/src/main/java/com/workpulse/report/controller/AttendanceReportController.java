package com.workpulse.report.controller;

import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;
import com.workpulse.report.service.AttendanceReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.util.UUID;
import com.workpulse.employee.enums.EmployeeWorkMode;

@RestController
@RequestMapping("/api/v1/reports/attendance")
@RequiredArgsConstructor
public class AttendanceReportController {

    private final AttendanceReportService attendanceReportService;

    @GetMapping("/summary")
    public AttendanceSummaryResponse getAttendanceSummary() {
        return attendanceReportService.getAttendanceSummary();
    }
    @GetMapping("/monthly-plan")
    public MonthlyWorkforcePlanResponse getMonthlyWorkforcePlan(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) UUID branchId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) EmployeeWorkMode workMode,
            @RequestParam(required = false) UUID employeeId
    ) {
        return attendanceReportService.getMonthlyWorkforcePlan(YearMonth.of(year, month), branchId, departmentId, workMode, employeeId);
    }

}