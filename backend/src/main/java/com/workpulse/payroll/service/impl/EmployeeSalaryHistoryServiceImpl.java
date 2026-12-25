package com.workpulse.payroll.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.payroll.dto.request.CreateEmployeeSalaryHistoryRequest;
import com.workpulse.payroll.dto.response.EmployeeSalaryHistoryResponse;
import com.workpulse.payroll.entity.EmployeeSalaryHistory;
import com.workpulse.payroll.repository.EmployeeSalaryHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeSalaryHistoryServiceImpl {

    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<EmployeeSalaryHistoryResponse> findForEmployee(UUID employeeId) {
        UUID organizationId = tenantService.getOrganizationId();
        employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        return salaryHistoryRepository.findAllByEmployee_IdAndOrganization_IdOrderByEffectiveFromDesc(
                employeeId, organizationId
        ).stream().map(EmployeeSalaryHistoryServiceImpl::toResponse).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public EmployeeSalaryHistoryResponse create(UUID employeeId, CreateEmployeeSalaryHistoryRequest request) {
        UUID organizationId = tenantService.getOrganizationId();
        Employee employee = employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        if (salaryHistoryRepository.existsByEmployee_IdAndOrganization_IdAndEffectiveFrom(
                employeeId, organizationId, request.effectiveFrom()
        )) {
            throw new BusinessException("A salary entry already exists for this effective date.");
        }

        EmployeeSalaryHistory history = new EmployeeSalaryHistory();
        history.setEmployee(employee);
        history.setOrganization(tenantService.getCurrentOrganization());
        history.setEffectiveFrom(request.effectiveFrom());
        history.setSalary(request.salary());
        history.setReason(request.reason().trim());
        history.setCreatedByUserId(tenantService.getUserId());
        EmployeeSalaryHistory saved = salaryHistoryRepository.save(history);

        if (!request.effectiveFrom().isAfter(LocalDate.now())) {
            salaryHistoryRepository.findFirstByEmployee_IdAndOrganization_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                    employeeId, organizationId, LocalDate.now()
            ).ifPresent(latest -> {
                employee.setSalary(latest.getSalary());
                employeeRepository.save(employee);
            });
        }

        auditLogService.log(AuditModule.PAYROLL, AuditAction.UPDATE, saved.getId(),
                "Employee salary history updated for " + employee.getFullName() + ".");
        return toResponse(saved);
    }

    private static EmployeeSalaryHistoryResponse toResponse(EmployeeSalaryHistory history) {
        return new EmployeeSalaryHistoryResponse(
                history.getId(),
                history.getEmployee().getId(),
                history.getEffectiveFrom(),
                history.getSalary(),
                history.getReason(),
                history.getCreatedAt()
        );
    }
}
