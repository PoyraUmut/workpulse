package com.workpulse.dashboard.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.dashboard.dto.DashboardResponse;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.organization.repository.OrganizationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {
    @Mock OrganizationRepository organizationRepository;
    @Mock DepartmentRepository departmentRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock LeaveRepository leaveRepository;
    @Mock AttendanceRepository attendanceRepository;
    @InjectMocks DashboardServiceImpl dashboardService;

    @Test
    void getDashboard_shouldReturnAggregatedDashboardMetrics() {
        // Arrange
        LocalDate today = LocalDate.now();
        when(organizationRepository.count()).thenReturn(2L);
        when(departmentRepository.count()).thenReturn(4L);
        when(employeeRepository.count()).thenReturn(10L);
        when(leaveRepository.countByStatus(LeaveStatus.PENDING)).thenReturn(3L);
        when(leaveRepository.countByStatus(LeaveStatus.APPROVED)).thenReturn(5L);
        when(leaveRepository.countByStatus(LeaveStatus.REJECTED)).thenReturn(1L);
        when(attendanceRepository.countByWorkDate(today)).thenReturn(8L);

        // Act
        DashboardResponse response = dashboardService.getDashboard();

        // Assert
        assertEquals(2L, response.totalOrganizations());
        assertEquals(4L, response.totalDepartments());
        assertEquals(10L, response.totalEmployees());
        assertEquals(3L, response.pendingLeaves());
        assertEquals(5L, response.approvedLeaves());
        assertEquals(1L, response.rejectedLeaves());
        assertEquals(8L, response.todayAttendances());
        assertEquals(2L, response.absentEmployees());
        verify(organizationRepository).count();
        verify(departmentRepository).count();
        verify(employeeRepository).count();
        verify(leaveRepository).countByStatus(LeaveStatus.PENDING);
        verify(leaveRepository).countByStatus(LeaveStatus.APPROVED);
        verify(leaveRepository).countByStatus(LeaveStatus.REJECTED);
        verify(attendanceRepository).countByWorkDate(today);
        verifyNoMoreInteractions(
                organizationRepository,
                departmentRepository,
                employeeRepository,
                leaveRepository,
                attendanceRepository
        );
    }
}
