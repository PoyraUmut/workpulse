package com.workpulse.payroll.service.impl;

import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.dto.response.PayrollResponse;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.enums.PayrollStatus;
import com.workpulse.payroll.mapper.PayrollMapper;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.payroll.service.PayrollService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollResponse create(CreatePayrollRequest request) {

        UUID organizationId = tenantService.getOrganizationId();

        Employee employee = employeeRepository
                .findByIdAndOrganizationId(
                        request.getEmployeeId(),
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found."));

        boolean exists = payrollRepository
                .existsByEmployeeIdAndPayrollPeriod(
                        employee.getId(),
                        request.getPayrollPeriod()
                );

        if (exists) {
            throw new BusinessException(
                    "Payroll already exists for this employee and period."
            );
        }

        Payroll payroll = PayrollMapper.toEntity(request, employee);
        YearMonth payrollMonth = YearMonth.from(request.getPayrollPeriod());
        Long approvedOvertimeMinutes = attendanceRepository.sumApprovedOvertimeMinutes(
                employee.getId(),
                organizationId,
                payrollMonth.atDay(1),
                payrollMonth.atEndOfMonth(),
                OvertimeApprovalStatus.APPROVED
        );
        payroll.setApprovedOvertimeMinutes(Math.toIntExact(approvedOvertimeMinutes == null ? 0L : approvedOvertimeMinutes));

        calculatePayroll(payroll);

        Payroll savedPayroll = payrollRepository.save(payroll);

        auditLogService.log(
                AuditModule.PAYROLL,
                AuditAction.CREATE,
                savedPayroll.getId(),
                "Payroll created for employee: "
                        + employee.getFirstName()
                        + " "
                        + employee.getLastName()
        );

        return PayrollMapper.toResponse(savedPayroll);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollResponse getById(UUID payrollId) {

        return PayrollMapper.toResponse(getPayroll(payrollId));
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public Page<PayrollResponse> getAll(Pageable pageable) {

        UUID organizationId = tenantService.getOrganizationId();

        return payrollRepository
                .findAllByEmployeeOrganizationId(
                        organizationId,
                        pageable
                )
                .map(PayrollMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Page<PayrollResponse> getMine(Pageable pageable) {

        UUID organizationId = tenantService.getOrganizationId();
        UUID userId = tenantService.getUserId();

        User user = userRepository.findByIdAndOrganization_Id(userId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Employee employee = user.getEmployee();
        if (employee == null) {
            return Page.empty(pageable);
        }

        return payrollRepository
                .findAllByEmployeeIdAndEmployeeOrganizationId(
                        employee.getId(),
                        organizationId,
                        pageable
                )
                .map(PayrollMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollResponse approve(UUID payrollId) {

        Payroll payroll = getPayroll(payrollId);

        if (payroll.getStatus() != PayrollStatus.PENDING) {
            throw new BusinessException(
                    "Only pending payrolls can be approved."
            );
        }

        payroll.setStatus(PayrollStatus.APPROVED);

        Payroll savedPayroll = payrollRepository.save(payroll);

        auditLogService.log(
                AuditModule.PAYROLL,
                AuditAction.APPROVE,
                savedPayroll.getId(),
                "Payroll approved."
        );

        return PayrollMapper.toResponse(savedPayroll);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollResponse pay(UUID payrollId) {

        Payroll payroll = getPayroll(payrollId);

        if (payroll.getStatus() != PayrollStatus.APPROVED) {
            throw new BusinessException(
                    "Only approved payrolls can be paid."
            );
        }

        payroll.setStatus(PayrollStatus.PAID);
        payroll.setPaymentDate(LocalDate.now());

        Payroll savedPayroll = payrollRepository.save(payroll);

        auditLogService.log(
                AuditModule.PAYROLL,
                AuditAction.PAY,
                savedPayroll.getId(),
                "Payroll marked as paid."
        );

        return PayrollMapper.toResponse(savedPayroll);
    }

    private Payroll getPayroll(UUID payrollId) {

        UUID organizationId = tenantService.getOrganizationId();

        return payrollRepository
                .findByIdAndEmployeeOrganizationId(
                        payrollId,
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payroll not found."));
    }

    private void calculatePayroll(Payroll payroll) {

        BigDecimal grossSalary = payroll.getBaseSalary()
                .add(payroll.getOvertimePayment())
                .add(payroll.getBonus());

        BigDecimal netSalary = grossSalary.subtract(
                payroll.getDeduction()
        );

        payroll.setGrossSalary(grossSalary);
        payroll.setNetSalary(netSalary);
    }

}