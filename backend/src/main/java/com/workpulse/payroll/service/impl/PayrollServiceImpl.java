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
import com.workpulse.payroll.entity.PayrollPeriod;
import com.workpulse.payroll.enums.PayrollPeriodStatus;
import com.workpulse.payroll.repository.PayrollPeriodRepository;
import com.workpulse.payroll.dto.response.PayrollPeriodResponse;
import com.workpulse.payroll.enums.PayrollStatus;
import com.workpulse.payroll.mapper.PayrollMapper;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.payroll.entity.EmployeeSalaryHistory;
import com.workpulse.payroll.repository.EmployeeSalaryHistoryRepository;
import com.workpulse.payroll.service.PayrollService;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;
    private final PayrollPeriodRepository payrollPeriodRepository;
    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollResponse create(CreatePayrollRequest request) {

        UUID organizationId = tenantService.getOrganizationId();

        YearMonth payrollMonth = YearMonth.from(request.getPayrollPeriod());
        LocalDate normalizedPeriod = payrollMonth.atDay(1);
        payrollPeriodRepository.ensurePeriodExists(
                organizationId, payrollMonth.getYear(), payrollMonth.getMonthValue());
        PayrollPeriod payrollPeriod = payrollPeriodRepository
                .findForUpdate(organizationId, payrollMonth.getYear(), payrollMonth.getMonthValue())
                .orElseThrow(() -> new BusinessException("Payroll period could not be initialized."));
        if (payrollPeriod.getStatus() == PayrollPeriodStatus.CLOSED) {
            throw new BusinessException("The payroll period is closed and cannot accept new payrolls.");
        }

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
                        normalizedPeriod
                );

        if (exists) {
            throw new BusinessException(
                    "Payroll already exists for this employee and period."
            );
        }

        BigDecimal effectiveSalary = salaryHistoryRepository
                .findFirstByEmployee_IdAndOrganization_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                        employee.getId(), organizationId, payrollMonth.atEndOfMonth()
                )
                .map(EmployeeSalaryHistory::getSalary)
                .orElse(employee.getSalary() == null ? request.getBaseSalary() : employee.getSalary());
        if (effectiveSalary == null) {
            throw new BusinessException("No effective salary is available for this payroll period.");
        }
        Payroll payroll = PayrollMapper.toEntity(request, employee);
        payroll.setBaseSalary(effectiveSalary);
        payroll.setPayrollPeriod(normalizedPeriod);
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
    @Transactional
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

        notifyEmployee(payroll, "Bordronuz onaylandı", payroll.getPayrollPeriod().getYear() + "-" + String.format("%02d", payroll.getPayrollPeriod().getMonthValue()) + " dönemi bordronuz onaylandı.");

        auditLogService.log(
                AuditModule.PAYROLL,
                AuditAction.APPROVE,
                savedPayroll.getId(),
                "Payroll approved."
        );

        return PayrollMapper.toResponse(savedPayroll);
    }

    @Override
    @Transactional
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

        notifyEmployee(payroll, "Bordronuz ödendi", payroll.getPayrollPeriod().getYear() + "-" + String.format("%02d", payroll.getPayrollPeriod().getMonthValue()) + " dönemi bordronuz ödendi.");

        auditLogService.log(
                AuditModule.PAYROLL,
                AuditAction.PAY,
                savedPayroll.getId(),
                "Payroll marked as paid."
        );

        return PayrollMapper.toResponse(savedPayroll);
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollPeriodResponse getPeriodStatus(int year, int month) {
        YearMonth period = validatePeriod(year, month);
        UUID organizationId = tenantService.getOrganizationId();
        long payrollCount = payrollRepository.countByEmployee_Organization_IdAndPayrollPeriodBetween(
                organizationId, period.atDay(1), period.atEndOfMonth());
        long paidCount = payrollRepository.countByEmployee_Organization_IdAndPayrollPeriodBetweenAndStatus(
                organizationId, period.atDay(1), period.atEndOfMonth(), PayrollStatus.PAID);
        PayrollPeriod record = payrollPeriodRepository
                .findByOrganization_IdAndYearAndMonth(organizationId, year, month)
                .orElse(null);
        return new PayrollPeriodResponse(year, month,
                record == null ? PayrollPeriodStatus.OPEN : record.getStatus(),
                payrollCount, paidCount, record == null ? null : record.getClosedAt());
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN')")
    public PayrollPeriodResponse closePeriod(int year, int month) {
        YearMonth period = validatePeriod(year, month);
        UUID organizationId = tenantService.getOrganizationId();
        PayrollPeriod record = payrollPeriodRepository.findForUpdate(organizationId, year, month)
                .orElseThrow(() -> new BusinessException("The payroll period has no payroll records to close."));
        if (record.getStatus() == PayrollPeriodStatus.CLOSED) {
            throw new BusinessException("The payroll period is already closed.");
        }

        long payrollCount = payrollRepository.countByEmployee_Organization_IdAndPayrollPeriodBetween(
                organizationId, period.atDay(1), period.atEndOfMonth());
        long paidCount = payrollRepository.countByEmployee_Organization_IdAndPayrollPeriodBetweenAndStatus(
                organizationId, period.atDay(1), period.atEndOfMonth(), PayrollStatus.PAID);
        if (payrollCount == 0 || paidCount != payrollCount) {
            throw new BusinessException("Every payroll in the period must be marked as paid before closing.");
        }

        record.setStatus(PayrollPeriodStatus.CLOSED);
        record.setClosedAt(LocalDateTime.now());
        record.setClosedByUserId(tenantService.getUserId());
        payrollPeriodRepository.save(record);
        auditLogService.log(AuditModule.PAYROLL, AuditAction.UPDATE, record.getId(),
                "Payroll period " + year + "-" + String.format("%02d", month) + " closed.");
        return new PayrollPeriodResponse(year, month, record.getStatus(), payrollCount, paidCount, record.getClosedAt());
    }

    private void notifyEmployee(Payroll payroll, String title, String message) {
        userRepository.findByEmployee_IdAndOrganization_Id(
                payroll.getEmployee().getId(),
                tenantService.getOrganizationId()
        ).ifPresent(user -> notificationService.create(
                new CreateNotificationRequest(title, message, NotificationType.PAYROLL, user.getId())
        ));
    }

    private YearMonth validatePeriod(int year, int month) {
        try {
            return YearMonth.of(year, month);
        } catch (java.time.DateTimeException exception) {
            throw new BusinessException("Invalid payroll period.");
        }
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
        BigDecimal baseSalary = payroll.getBaseSalary().setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal overtimePayment = payroll.getOvertimePayment().setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal bonus = payroll.getBonus().setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal mealAllowance = payroll.getMealAllowance().setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal transportAllowance = payroll.getTransportAllowance().setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal deduction = payroll.getDeduction().setScale(2, java.math.RoundingMode.HALF_UP);

        BigDecimal grossSalary = baseSalary.add(overtimePayment).add(bonus).add(mealAllowance).add(transportAllowance);
        if (deduction.compareTo(grossSalary) > 0) {
            throw new BusinessException("Payroll deductions cannot exceed gross salary.");
        }

        BigDecimal netSalary = grossSalary.subtract(deduction).setScale(2, java.math.RoundingMode.HALF_UP);
        payroll.setBaseSalary(baseSalary);
        payroll.setOvertimePayment(overtimePayment);
        payroll.setBonus(bonus);
        payroll.setMealAllowance(mealAllowance);
        payroll.setTransportAllowance(transportAllowance);
        payroll.setDeduction(deduction);
        payroll.setGrossSalary(grossSalary);
        payroll.setNetSalary(netSalary);
    }

}