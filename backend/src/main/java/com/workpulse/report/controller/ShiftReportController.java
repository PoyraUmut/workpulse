package com.workpulse.report.controller;

import com.workpulse.report.dto.response.ShiftReportSummaryResponse;
import com.workpulse.report.service.impl.ShiftReportServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/shifts")
@RequiredArgsConstructor
public class ShiftReportController {

    private final ShiftReportServiceImpl shiftReportService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ShiftReportSummaryResponse getSummary() {
        return shiftReportService.getSummary();
    }
}
