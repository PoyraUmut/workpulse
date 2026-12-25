package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.report.dto.response.PayrollSummaryResponse;
import com.workpulse.report.service.PayrollReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PayrollReportServiceImpl implements PayrollReportService {

    private final PayrollRepository payrollRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollSummaryResponse getPayrollSummary() {

        UUID organizationId = tenantService.getOrganizationId();

        return new PayrollSummaryResponse(
                payrollRepository.countByEmployeeOrganizationId(organizationId),
                payrollRepository.getTotalNetSalary(organizationId),
                payrollRepository.getAverageNetSalary(organizationId),
                payrollRepository.getHighestNetSalary(organizationId),
                payrollRepository.getLowestNetSalary(organizationId)
        );
    }
}