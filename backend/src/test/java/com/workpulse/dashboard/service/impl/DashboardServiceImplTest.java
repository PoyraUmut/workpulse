package com.workpulse.dashboard.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.audit.entity.AuditLog;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.repository.AuditLogRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.dashboard.dto.DashboardResponse;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {
    @Mock EmployeeRepository employeeRepository;
    @Mock LeaveRepository leaveRepository;
    @Mock AttendanceRepository attendanceRepository;
    @Mock AuditLogRepository auditLogRepository;
    @Mock TenantService tenantService;
    @InjectMocks DashboardServiceImpl dashboardService;

    @Test
    void getDashboard_shouldReturnCurrentOrganizationMetrics() {
        // Arrange
        UUID organizationId = UUID.randomUUID();
        LocalDate today = LocalDate.now();
        LocalDateTime activityTime = LocalDateTime.now();
        AuditLog auditLog = mock(AuditLog.class);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        )).thenReturn(10L);
        when(attendanceRepository
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                )).thenReturn(8L);
        when(leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        )).thenReturn(3L);
        when(auditLog.getModule()).thenReturn(AuditModule.EMPLOYEE);
        when(auditLog.getAction()).thenReturn(AuditAction.CREATE);
        when(auditLog.getCreatedAt()).thenReturn(activityTime);
        when(auditLogRepository.findTop5ByOrganizationIdOrderByCreatedAtDesc(
                organizationId
        )).thenReturn(List.of(auditLog));

        // Act
        DashboardResponse response = dashboardService.getDashboard();

        // Assert
        assertEquals(10L, response.activeEmployees());
        assertEquals(8L, response.todayPresentEmployees());
        assertEquals(3L, response.pendingLeaveRequests());
        assertEquals(2L, response.todayAbsentEmployees());
        assertEquals(1, response.recentActivities().size());
        assertEquals(AuditModule.EMPLOYEE, response.recentActivities().getFirst().module());
        assertEquals(AuditAction.CREATE, response.recentActivities().getFirst().action());
        assertEquals(activityTime, response.recentActivities().getFirst().createdAt());
        verify(tenantService).getOrganizationId();
        verify(employeeRepository).countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );
        verify(attendanceRepository)
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                );
        verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        );
        verify(auditLogRepository).findTop5ByOrganizationIdOrderByCreatedAtDesc(
                organizationId
        );
        verifyNoMoreInteractions(
                employeeRepository,
                leaveRepository,
                attendanceRepository,
                auditLogRepository,
                tenantService
        );
    }

    @Test
    void getDashboard_shouldScopeEveryQueryToCurrentTenant() {
        UUID organizationId = UUID.randomUUID();
        LocalDate today = LocalDate.now();

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        )).thenReturn(0L);
        when(attendanceRepository
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                )).thenReturn(0L);
        when(leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        )).thenReturn(0L);
        when(auditLogRepository.findTop5ByOrganizationIdOrderByCreatedAtDesc(
                organizationId
        )).thenReturn(List.of());

        dashboardService.getDashboard();

        verify(tenantService).getOrganizationId();
        verify(employeeRepository).countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );
        verify(attendanceRepository)
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                );
        verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        );
        verify(auditLogRepository).findTop5ByOrganizationIdOrderByCreatedAtDesc(
                organizationId
        );
        verifyNoMoreInteractions(
                employeeRepository,
                leaveRepository,
                attendanceRepository,
                auditLogRepository,
                tenantService
        );
    }
}
