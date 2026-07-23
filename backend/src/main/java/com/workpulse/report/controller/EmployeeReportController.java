package com.workpulse.report.controller;

import com.workpulse.report.dto.response.EmployeeSummaryResponse;
import com.workpulse.report.service.EmployeeReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/employees")
@RequiredArgsConstructor
public class EmployeeReportController {

    private final EmployeeReportService employeeReportService;

    @GetMapping("/summary")
    public EmployeeSummaryResponse getEmployeeSummary() {
        return employeeReportService.getEmployeeSummary();
    }

}