package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.EmployeeSummaryResponse;
import com.workpulse.report.service.EmployeeReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeReportServiceImpl implements EmployeeReportService {

    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')')")
    public EmployeeSummaryResponse getEmployeeSummary() {

        UUID organizationId = tenantService.getOrganizationId();

        long totalEmployees = employeeRepository.countByOrganizationId(
                organizationId
        );

        long activeEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );

        long onLeaveEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ON_LEAVE
        );

        long inactiveEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.INACTIVE
        );

        LocalDate now = LocalDate.now();

        long hiredThisMonth = employeeRepository.countByOrganizationIdAndHireDateBetween(
                organizationId,
                now.withDayOfMonth(1),
                now.withDayOfMonth(now.lengthOfMonth())
        );

        return new EmployeeSummaryResponse(
                totalEmployees,
                activeEmployees,
                onLeaveEmployees,
                inactiveEmployees,
                hiredThisMonth
        );
    }
}