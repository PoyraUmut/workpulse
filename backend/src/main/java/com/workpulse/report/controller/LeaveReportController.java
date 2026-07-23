package com.workpulse.report.controller;

import com.workpulse.report.dto.response.LeaveSummaryResponse;
import com.workpulse.report.service.LeaveReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/leaves")
@RequiredArgsConstructor
public class LeaveReportController {

    private final LeaveReportService leaveReportService;

    @GetMapping("/summary")
    public LeaveSummaryResponse getLeaveSummary() {
        return leaveReportService.getLeaveSummary();
    }
}