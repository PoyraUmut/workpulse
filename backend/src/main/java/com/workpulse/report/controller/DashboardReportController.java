package com.workpulse.report.controller;

import com.workpulse.report.dto.response.DashboardReportResponse;
import com.workpulse.report.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class DashboardReportController {

    private final DashboardReportService reportService;

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardReportResponse> getDashboardReport() {

        DashboardReportResponse response = reportService.getDashboardReport();

        return ResponseEntity.ok(response);
    }

}