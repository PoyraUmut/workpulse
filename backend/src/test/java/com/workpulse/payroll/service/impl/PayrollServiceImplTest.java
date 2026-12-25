package com.workpulse.payroll.service.impl;

import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.entity.PayrollStatutorySnapshot;
import com.workpulse.payroll.entity.PayrollPeriod;
import com.workpulse.payroll.entity.PayrollAdjustment;
import com.workpulse.payroll.entity.EmployeeSalaryHistory;
import com.workpulse.payroll.dto.request.CreatePayrollAdjustmentRequest;
import com.workpulse.payroll.enums.PayrollAdjustmentStatus;
import com.workpulse.payroll.enums.PayrollAdjustmentType;
import com.workpulse.payroll.enums.PayrollPeriodStatus;
import com.workpulse.payroll.repository.PayrollPeriodRepository;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.payroll.repository.PayrollAdjustmentRepository;
import com.workpulse.payroll.repository.EmployeeSalaryHistoryRepository;
import com.workpulse.payroll.service.PayrollStatutoryService;
import com.workpulse.payroll.enums.PayrollStatus;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class PayrollServiceImplTest {

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private PayrollAdjustmentRepository adjustmentRepository;

    @Mock
    private EmployeeSalaryHistoryRepository salaryHistoryRepository;

    @Mock
    private PayrollPeriodRepository payrollPeriodRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private User user;

    @Mock
    private TenantService tenantService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private PayrollStatutoryService statutoryService;

    @Mock
    private Employee employee;

    @InjectMocks
    private PayrollServiceImpl payrollService;

    private UUID organizationId;
    private UUID employeeId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        organizationId = UUID.randomUUID();
        employeeId = UUID.randomUUID();
        userId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
    }

    @Test
    void create_shouldSnapshotApprovedOvertimeMinutesForWholePayrollMonth() {
        stubCreatePayroll();
        when(attendanceRepository.sumApprovedOvertimeMinutes(
                employeeId,
                organizationId,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                OvertimeApprovalStatus.APPROVED
        )).thenReturn(125L);

        var response = payrollService.create(createRequest());

        assertEquals(125, response.getApprovedOvertimeMinutes());
        assertEquals(new BigDecimal("1500.00"), response.getOvertimePayment());
        verify(attendanceRepository).sumApprovedOvertimeMinutes(
                employeeId,
                organizationId,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                OvertimeApprovalStatus.APPROVED
        );
    }

    @Test
    void create_shouldRejectDeductionsGreaterThanGrossSalary() {
        stubCreatePayroll();
        CreatePayrollRequest request = createRequest();
        request.setDeduction(new BigDecimal("31500.01"));

        assertThrows(BusinessException.class, () -> payrollService.create(request));
        verify(payrollRepository, never()).save(any(Payroll.class));
    }

    @Test
    void create_shouldCalculateGrossAndNetSalaryFromPayrollComponents() {
        stubCreatePayroll();
        CreatePayrollRequest request = createRequest();
        request.setOvertimePayment(new BigDecimal("1250.555"));
        request.setBonus(new BigDecimal("500.005"));
        request.setMealAllowance(new BigDecimal("300.00"));
        request.setTransportAllowance(new BigDecimal("100.00"));
        request.setDeduction(new BigDecimal("1000.005"));

        var response = payrollService.create(request);

        assertEquals(new BigDecimal("32150.57"), response.getGrossSalary());
        assertEquals(new BigDecimal("31150.56"), response.getNetSalary());
        assertEquals(new BigDecimal("1250.56"), response.getOvertimePayment());
        assertEquals(new BigDecimal("500.01"), response.getBonus());
        assertEquals(new BigDecimal("300.00"), response.getMealAllowance());
        assertEquals(new BigDecimal("100.00"), response.getTransportAllowance());
        assertEquals(new BigDecimal("1000.01"), response.getDeduction());
        assertEquals(new BigDecimal("300.00"), response.getComponents().get(3).getAmount());
        assertEquals(new BigDecimal("100.00"), response.getComponents().get(4).getAmount());
        assertEquals(6, response.getComponents().size());
        assertEquals("BASE_SALARY", response.getComponents().get(0).getCode());
        assertEquals("EARNING", response.getComponents().get(0).getType());
        assertEquals("MEAL_ALLOWANCE", response.getComponents().get(3).getCode());
        verify(statutoryService).calculateAndSave(any(Payroll.class), org.mockito.ArgumentMatchers.eq(30));
        assertEquals("TRANSPORT_ALLOWANCE", response.getComponents().get(4).getCode());
        assertEquals("DEDUCTION", response.getComponents().get(5).getType());
    }

    @Test
    void create_shouldUseZeroWhenNoApprovedOvertimeExists() {
        stubCreatePayroll();
        when(attendanceRepository.sumApprovedOvertimeMinutes(
                employeeId,
                organizationId,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31),
                OvertimeApprovalStatus.APPROVED
        )).thenReturn(null);

        var response = payrollService.create(createRequest());

        assertEquals(0, response.getApprovedOvertimeMinutes());
    }

    @Test
    void getById_shouldNotExposePayrollFromAnotherOrganization() {
        UUID payrollId = UUID.randomUUID();
        when(payrollRepository.findByIdAndEmployeeOrganizationId(payrollId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> payrollService.getById(payrollId));

        verify(payrollRepository).findByIdAndEmployeeOrganizationId(payrollId, organizationId);
    }

    @Test
    void approveAdjustment_shouldNotExposeAdjustmentFromAnotherOrganization() {
        UUID adjustmentId = UUID.randomUUID();
        when(adjustmentRepository.findByIdAndOrganization_Id(adjustmentId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> payrollService.approveAdjustment(adjustmentId));

        verify(adjustmentRepository).findByIdAndOrganization_Id(adjustmentId, organizationId);
        verifyNoInteractions(payrollRepository, payrollPeriodRepository, statutoryService);
    }

    @Test
    void getMine_shouldQueryPayrollsForAuthenticatedEmployeesProfileOnly() {
        var pageable = PageRequest.of(0, 10);
        when(tenantService.getUserId()).thenReturn(userId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(employee);
        when(employee.getId()).thenReturn(employeeId);
        when(payrollRepository.findAllByEmployeeIdAndEmployeeOrganizationId(
                employeeId, organizationId, pageable
        )).thenReturn(Page.empty(pageable));

        var response = payrollService.getMine(pageable);

        assertEquals(0, response.getTotalElements());
        verify(payrollRepository).findAllByEmployeeIdAndEmployeeOrganizationId(
                employeeId, organizationId, pageable
        );
    }

    @Test
    void getMine_shouldReturnEmptyWhenUserHasNoEmployeeProfile() {
        var pageable = PageRequest.of(0, 10);
        when(tenantService.getUserId()).thenReturn(userId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId))
                .thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(null);

        var response = payrollService.getMine(pageable);

        assertEquals(0, response.getTotalElements());
        verify(payrollRepository, never()).findAllByEmployeeIdAndEmployeeOrganizationId(
                any(), any(), any()
        );
    }


    @Test
    void approve_shouldNotifyEmployeeWhenPayrollIsApproved() {
        Payroll payroll = new Payroll();
        payroll.setStatus(PayrollStatus.PENDING);
        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(LocalDate.of(2026, 12, 1));
        when(payrollRepository.findByIdAndEmployeeOrganizationId(any(), org.mockito.ArgumentMatchers.eq(organizationId)))
                .thenReturn(Optional.of(payroll));
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getFirstName()).thenReturn("Ada");
        when(employee.getLastName()).thenReturn("Lovelace");
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId))
                .thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(payrollRepository.save(payroll)).thenReturn(payroll);

        payrollService.approve(UUID.randomUUID());

        verify(notificationService).create(new CreateNotificationRequest(
                "Bordronuz onaylandı", "2026-12 dönemi bordronuz onaylandı.", NotificationType.PAYROLL, userId
        ));
    }

    @Test
    void pay_shouldNotifyEmployeeWhenPayrollIsPaid() {
        Payroll payroll = new Payroll();
        payroll.setStatus(PayrollStatus.APPROVED);
        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(LocalDate.of(2026, 12, 1));
        when(payrollRepository.findByIdAndEmployeeOrganizationId(any(), org.mockito.ArgumentMatchers.eq(organizationId)))
                .thenReturn(Optional.of(payroll));
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getFirstName()).thenReturn("Ada");
        when(employee.getLastName()).thenReturn("Lovelace");
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId))
                .thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(userId);
        when(payrollRepository.save(payroll)).thenReturn(payroll);

        payrollService.pay(UUID.randomUUID());

        verify(notificationService).create(new CreateNotificationRequest(
                "Bordronuz ödendi", "2026-12 dönemi bordronuz ödendi.", NotificationType.PAYROLL, userId
        ));
    }


    @Test
    void create_shouldUseSalaryEffectiveForPayrollPeriod() {
        stubCreatePayroll();
        EmployeeSalaryHistory history = new EmployeeSalaryHistory();
        history.setSalary(new BigDecimal("27500.00"));
        when(salaryHistoryRepository.findFirstByEmployee_IdAndOrganization_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
                employeeId, organizationId, LocalDate.of(2026, 12, 31)
        )).thenReturn(Optional.of(history));

        var response = payrollService.create(createRequest());

        assertEquals(new BigDecimal("27500.00"), response.getBaseSalary());
    }

    @Test
    void createAdjustment_shouldCarryPaidPayrollCorrectionIntoNextOpenPeriod() {
        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(LocalDate.of(2026, 12, 1));
        payroll.setStatus(PayrollStatus.PAID);
        PayrollPeriod closedPeriod = new PayrollPeriod();
        closedPeriod.setStatus(PayrollPeriodStatus.CLOSED);
        when(payrollRepository.findByIdAndEmployeeOrganizationId(any(), org.mockito.ArgumentMatchers.eq(organizationId)))
                .thenReturn(Optional.of(payroll));
        when(payrollPeriodRepository.findByOrganization_IdAndYearAndMonth(organizationId, 2026, 12))
                .thenReturn(Optional.of(closedPeriod));
        when(payrollPeriodRepository.findByOrganization_IdAndYearAndMonth(organizationId, 2027, 1))
                .thenReturn(Optional.empty());
        when(employee.getFullName()).thenReturn("Ada Lovelace");
        when(adjustmentRepository.save(any(PayrollAdjustment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = payrollService.createAdjustment(
                UUID.randomUUID(),
                new CreatePayrollAdjustmentRequest(PayrollAdjustmentType.EARNING, new BigDecimal("250.00"), "Missed allowance")
        );

        assertEquals(LocalDate.of(2027, 1, 1), response.adjustmentPeriod());
        assertEquals(PayrollAdjustmentStatus.PENDING, response.status());
    }

    @Test
    void approveAdjustment_shouldApplyApprovedEarningToOpenPendingPayroll() {
        Payroll payroll = new Payroll();
        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(LocalDate.of(2026, 12, 1));
        payroll.setStatus(PayrollStatus.PENDING);
        payroll.setBaseSalary(new BigDecimal("1000.00"));
        PayrollStatutorySnapshot snapshot = new PayrollStatutorySnapshot();
        snapshot.setWorkedDays(30);
        payroll.setStatutorySnapshot(snapshot);
        PayrollPeriod openPeriod = new PayrollPeriod();
        openPeriod.setStatus(PayrollPeriodStatus.OPEN);
        PayrollAdjustment adjustment = new PayrollAdjustment();
        adjustment.setOriginalPayroll(payroll);
        adjustment.setEmployee(employee);
        adjustment.setAdjustmentPeriod(LocalDate.of(2026, 12, 1));
        adjustment.setType(PayrollAdjustmentType.EARNING);
        adjustment.setAmount(new BigDecimal("100.00"));
        adjustment.setReason("Correction");
        adjustment.setStatus(PayrollAdjustmentStatus.PENDING);
        when(employee.getId()).thenReturn(employeeId);
        when(adjustmentRepository.findByIdAndOrganization_Id(any(), org.mockito.ArgumentMatchers.eq(organizationId)))
                .thenReturn(Optional.of(adjustment));
        when(payrollRepository.findByEmployeeIdAndPayrollPeriodAndEmployeeOrganizationId(
                employeeId, LocalDate.of(2026, 12, 1), organizationId
        ))
                .thenReturn(Optional.of(payroll));
        when(payrollPeriodRepository.findByOrganization_IdAndYearAndMonth(organizationId, 2026, 12))
                .thenReturn(Optional.of(openPeriod));
        when(payrollRepository.save(payroll)).thenReturn(payroll);
        when(adjustmentRepository.save(adjustment)).thenReturn(adjustment);

        payrollService.approveAdjustment(UUID.randomUUID());

        assertEquals(new BigDecimal("1100.00"), payroll.getGrossSalary());
        assertEquals(new BigDecimal("1100.00"), payroll.getNetSalary());
        assertEquals(new BigDecimal("100.00"), payroll.getAdjustmentEarnings());
        assertEquals(PayrollAdjustmentStatus.APPROVED, adjustment.getStatus());
        verify(statutoryService).calculateAndSave(payroll, 30);
        verify(payrollRepository).findByEmployeeIdAndPayrollPeriodAndEmployeeOrganizationId(
                employeeId, LocalDate.of(2026, 12, 1), organizationId
        );
    }

    private void stubCreatePayroll() {
        PayrollPeriod payrollPeriod = new PayrollPeriod();
        payrollPeriod.setStatus(PayrollPeriodStatus.OPEN);
        when(payrollPeriodRepository.ensurePeriodExists(organizationId, 2026, 12)).thenReturn(1);
        when(payrollPeriodRepository.findForUpdate(organizationId, 2026, 12))
                .thenReturn(Optional.of(payrollPeriod));
        when(employeeRepository.findByIdAndOrganizationId(employeeId, organizationId))
                .thenReturn(Optional.of(employee));
        when(employee.getId()).thenReturn(employeeId);
        lenient().when(employee.getFirstName()).thenReturn("Ada");
        lenient().when(employee.getLastName()).thenReturn("Lovelace");
        when(payrollRepository.existsByEmployeeIdAndPayrollPeriod(
                employeeId, LocalDate.of(2026, 12, 1)
        )).thenReturn(false);
        lenient().when(payrollRepository.save(any(Payroll.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CreatePayrollRequest createRequest() {
        CreatePayrollRequest request = new CreatePayrollRequest();
        request.setEmployeeId(employeeId);
        request.setPayrollPeriod(LocalDate.of(2026, 12, 15));
        request.setBaseSalary(new BigDecimal("30000.00"));
        request.setOvertimePayment(new BigDecimal("1500.00"));
        request.setBonus(BigDecimal.ZERO);
        request.setDeduction(BigDecimal.ZERO);
        return request;
    }
}
