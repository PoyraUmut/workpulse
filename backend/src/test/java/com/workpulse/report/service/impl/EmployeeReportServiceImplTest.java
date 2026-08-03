package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.EmployeeSummaryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeReportServiceImplTest {
    @Mock private EmployeeRepository employeeRepository;
    @Mock private TenantService tenantService;
    @InjectMocks private EmployeeReportServiceImpl employeeReportService;

    @Test
    void getEmployeeSummary_shouldReturnCurrentOrganizationMetrics() {
        // Arrange
        UUID organizationId = UUID.randomUUID();
        LocalDate today = LocalDate.now();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.countByOrganizationId(organizationId)).thenReturn(10L);
        when(employeeRepository.countByOrganizationIdAndStatus(organizationId, EmployeeStatus.ACTIVE)).thenReturn(7L);
        when(employeeRepository.countByOrganizationIdAndStatus(organizationId, EmployeeStatus.ON_LEAVE)).thenReturn(2L);
        when(employeeRepository.countByOrganizationIdAndStatus(organizationId, EmployeeStatus.INACTIVE)).thenReturn(1L);
        when(employeeRepository.countByOrganizationIdAndHireDateBetween(organizationId, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth()))).thenReturn(3L);
        // Act
        EmployeeSummaryResponse response = employeeReportService.getEmployeeSummary();
        // Assert
        assertEquals(10L, response.totalEmployees()); assertEquals(7L, response.activeEmployees()); assertEquals(2L, response.onLeaveEmployees()); assertEquals(1L, response.inactiveEmployees()); assertEquals(3L, response.hiredThisMonth());
        verify(tenantService).getOrganizationId(); verify(employeeRepository).countByOrganizationId(organizationId); verify(employeeRepository).countByOrganizationIdAndStatus(organizationId, EmployeeStatus.ACTIVE); verify(employeeRepository).countByOrganizationIdAndStatus(organizationId, EmployeeStatus.ON_LEAVE); verify(employeeRepository).countByOrganizationIdAndStatus(organizationId, EmployeeStatus.INACTIVE); verify(employeeRepository).countByOrganizationIdAndHireDateBetween(organizationId, today.withDayOfMonth(1), today.withDayOfMonth(today.lengthOfMonth())); verifyNoMoreInteractions(tenantService, employeeRepository);
    }
}
