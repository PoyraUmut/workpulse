package com.workpulse.report.controller;

import com.workpulse.report.dto.response.DepartmentSummaryResponse;
import com.workpulse.report.service.DepartmentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/departments")
@RequiredArgsConstructor
public class DepartmentReportController {

    private final DepartmentReportService departmentReportService;

    @GetMapping("/summary")
    public DepartmentSummaryResponse getDepartmentSummary() {
        return departmentReportService.getDepartmentSummary();
    }
}