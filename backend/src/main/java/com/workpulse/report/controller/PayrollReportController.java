package com.workpulse.report.controller;

import com.workpulse.report.dto.response.PayrollSummaryResponse;
import com.workpulse.report.service.PayrollReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports/payroll")
@RequiredArgsConstructor
public class PayrollReportController {

    private final PayrollReportService payrollReportService;

    @GetMapping("/summary")
    public PayrollSummaryResponse getPayrollSummary() {
        return payrollReportService.getPayrollSummary();
    }
}