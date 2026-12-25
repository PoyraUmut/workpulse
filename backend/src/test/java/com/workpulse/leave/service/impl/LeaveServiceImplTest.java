package com.workpulse.leave.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.entity.BaseEntity;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.holiday.repository.HolidayRepository;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.enums.LeaveType;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.service.LeaveBalanceService;
import com.workpulse.notification.service.NotificationService;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.domain.Page;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceImplTest {

    @Mock
    private TenantService tenantService;

    @Mock
    private LeaveRepository leaveRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private HolidayRepository holidayRepository;

    @Mock
    private LeaveBalanceService leaveBalanceService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private LeaveServiceImpl leaveService;

    @Test
    void approve_shouldAllowManagerToApproveDirectReportLeave() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID leaveId = UUID.randomUUID();
        Employee manager = employee(UUID.randomUUID(), "Ada", "Lovelace");
        manager.setIsManager(true);
        Employee report = employee(UUID.randomUUID(), "Grace", "Hopper");
        report.setManager(manager);
        LeaveRequest leave = pendingLeave(leaveId, report);
        User approver = mock(User.class);
        User employeeUser = mock(User.class);
        UUID employeeUserId = UUID.randomUUID();

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(leaveRepository.findByIdAndEmployeeOrganizationId(leaveId, organizationId)).thenReturn(Optional.of(leave));
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(approver));
        when(approver.getEmployee()).thenReturn(manager);
        when(employeeUser.getId()).thenReturn(employeeUserId);
        when(userRepository.findByEmployee_IdAndOrganization_Id(report.getId(), organizationId)).thenReturn(Optional.of(employeeUser));
        when(leaveRepository.save(leave)).thenReturn(leave);

        var response = leaveService.approve(leaveId);

        assertEquals(LeaveStatus.APPROVED, response.status());
        assertEquals(manager.getId(), response.approvedBy());
        assertNotNull(response.approvedAt());
        verify(leaveRepository).save(leave);
        verify(notificationService).create(new CreateNotificationRequest(
                "İzin talebiniz onaylandı",
                "İzin talebiniz " + leave.getStartDate() + " - " + leave.getEndDate() + " tarihleri için onaylandı.",
                NotificationType.LEAVE,
                employeeUserId
        ));
        verify(auditLogService).log(AuditModule.LEAVE, AuditAction.APPROVE, leaveId, "Leave request approved.");
    }

    @Test
    void approve_shouldHideLeaveOutsideManagersDirectReports() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID leaveId = UUID.randomUUID();
        Employee manager = employee(UUID.randomUUID(), "Ada", "Lovelace");
        Employee otherManager = employee(UUID.randomUUID(), "Alan", "Turing");
        manager.setIsManager(true);
        otherManager.setIsManager(true);
        Employee report = employee(UUID.randomUUID(), "Grace", "Hopper");
        report.setManager(otherManager);
        LeaveRequest leave = pendingLeave(leaveId, report);
        User approver = mock(User.class);

        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(leaveRepository.findByIdAndEmployeeOrganizationId(leaveId, organizationId)).thenReturn(Optional.of(leave));
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(approver));
        when(approver.getEmployee()).thenReturn(manager);

        assertThrows(ResourceNotFoundException.class, () -> leaveService.approve(leaveId));

        verify(leaveRepository, never()).save(any());
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findAll_shouldLimitManagerResultsToDirectReports() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Employee manager = employee(UUID.randomUUID(), "Ada", "Lovelace");
        manager.setIsManager(true);
        User managerUser = mock(User.class);
        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(managerUser));
        when(managerUser.getEmployee()).thenReturn(manager);
        when(leaveRepository.findAllByEmployee_Manager_IdAndEmployee_Organization_Id(
                manager.getId(), organizationId, org.springframework.data.domain.Pageable.unpaged()))
                .thenReturn(Page.empty());

        leaveService.findAll(org.springframework.data.domain.Pageable.unpaged());

        verify(leaveRepository).findAllByEmployee_Manager_IdAndEmployee_Organization_Id(
                manager.getId(), organizationId, org.springframework.data.domain.Pageable.unpaged());
        verify(leaveRepository, never()).findAllByEmployeeOrganizationId(any(), any());
    }

    @Test
    void cancelOwn_shouldRejectLeaveBelongingToAnotherEmployeeInSameOrganization() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID leaveId = UUID.randomUUID();
        Employee currentEmployee = employee(UUID.randomUUID(), "Current", "Employee");
        Employee otherEmployee = employee(UUID.randomUUID(), "Other", "Employee");
        User currentUser = mock(User.class);
        LeaveRequest otherEmployeesLeave = pendingLeave(leaveId, otherEmployee);
        otherEmployeesLeave.setStartDate(LocalDate.now().plusDays(5));
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(currentUser));
        when(currentUser.getEmployee()).thenReturn(currentEmployee);
        when(leaveRepository.findByIdAndEmployeeOrganizationId(leaveId, organizationId))
                .thenReturn(Optional.of(otherEmployeesLeave));

        assertThrows(ResourceNotFoundException.class, () -> leaveService.cancelOwn(leaveId));

        verify(leaveRepository, never()).save(any());
        verifyNoInteractions(leaveBalanceService);
    }

    private void setId(BaseEntity entity, UUID id) {
        try {
            Field field = BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private Employee employee(UUID id, String firstName, String lastName) {
        Employee employee = new Employee();
        setId(employee, id);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        return employee;
    }

    private LeaveRequest pendingLeave(UUID id, Employee employee) {
        LeaveRequest leave = new LeaveRequest();
        setId(leave, id);
        leave.setEmployee(employee);
        leave.setLeaveType(LeaveType.ANNUAL);
        leave.setStartDate(LocalDate.of(2026, 12, 28));
        leave.setEndDate(LocalDate.of(2026, 12, 30));
        leave.setTotalDays(3);
        leave.setReason("Personal");
        leave.setStatus(LeaveStatus.PENDING);
        return leave;
    }
}