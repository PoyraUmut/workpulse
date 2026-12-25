package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.department.enums.DepartmentStatus;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.DepartmentSummaryResponse;
import com.workpulse.report.service.DepartmentReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartmentReportServiceImpl implements DepartmentReportService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public DepartmentSummaryResponse getDepartmentSummary() {

        UUID organizationId = tenantService.getOrganizationId();

        long totalDepartments = departmentRepository.countByOrganizationId(
                organizationId
        );

        long activeDepartments =
                departmentRepository.countByOrganizationIdAndStatus(
                        organizationId,
                        DepartmentStatus.ACTIVE
                );

        long totalEmployees =
                employeeRepository.countByOrganizationIdAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE
                );

        BigDecimal averageEmployeesPerDepartment;

        if (totalDepartments == 0) {
            averageEmployeesPerDepartment = BigDecimal.ZERO;
        } else {
            averageEmployeesPerDepartment =
                    BigDecimal.valueOf(totalEmployees)
                            .divide(
                                    BigDecimal.valueOf(totalDepartments),
                                    2,
                                    RoundingMode.HALF_UP
                            );
        }

        return new DepartmentSummaryResponse(
                totalDepartments,
                activeDepartments,
                totalEmployees,
                averageEmployeesPerDepartment
        );
    }
}