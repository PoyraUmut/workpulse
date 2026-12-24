package com.workpulse.payroll.service.impl;

import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.repository.PayrollRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayrollServiceImplTest {

    @Mock
    private PayrollRepository payrollRepository;

    @Mock
    private AttendanceRepository attendanceRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private Employee employee;

    @InjectMocks
    private PayrollServiceImpl payrollService;

    private UUID organizationId;
    private UUID employeeId;

    @BeforeEach
    void setUp() {
        organizationId = UUID.randomUUID();
        employeeId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId, organizationId))
                .thenReturn(Optional.of(employee));
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getFirstName()).thenReturn("Ada");
        when(employee.getLastName()).thenReturn("Lovelace");
        when(payrollRepository.existsByEmployeeIdAndPayrollPeriod(
                employeeId, LocalDate.of(2026, 12, 15)
        )).thenReturn(false);
        when(payrollRepository.save(any(Payroll.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void create_shouldSnapshotApprovedOvertimeMinutesForWholePayrollMonth() {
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
    void create_shouldUseZeroWhenNoApprovedOvertimeExists() {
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
