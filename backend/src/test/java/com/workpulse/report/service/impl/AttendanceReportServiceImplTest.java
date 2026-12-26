package com.workpulse.report.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.enums.EmployeeWorkMode;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceReportServiceImplTest {
 @Mock AttendanceRepository attendanceRepository; @Mock ShiftAssignmentRepository shiftAssignmentRepository; @Mock EmployeeRepository employeeRepository; @Mock OrganizationSettingsRepository organizationSettingsRepository; @Mock TenantService tenantService; @InjectMocks AttendanceReportServiceImpl attendanceReportService;
 @Test void getAttendanceSummary_shouldCalculateRateAndClampAbsences() {
  // Arrange
  UUID id=UUID.randomUUID(); LocalDate today=LocalDate.now(); when(tenantService.getOrganizationId()).thenReturn(id); when(shiftAssignmentRepository.countExpectedEmployees(id,EmployeeStatus.ACTIVE,today.atStartOfDay(),today.plusDays(1).atStartOfDay(),LeaveStatus.APPROVED,today)).thenReturn(4L); OrganizationSettings settings=mock(OrganizationSettings.class); when(organizationSettingsRepository.findByOrganizationId(id)).thenReturn(Optional.of(settings)); when(settings.getWorkingDays()).thenReturn(List.of(DayOfWeek.values())); when(employeeRepository.countExpectedStandardEmployees(id,EmployeeStatus.ACTIVE,List.of(EmployeeWorkMode.STANDARD,EmployeeWorkMode.REMOTE),LeaveStatus.APPROVED,today,today.atStartOfDay(),today.plusDays(1).atStartOfDay())).thenReturn(2L); when(attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT)).thenReturn(3L);
  // Act
  AttendanceSummaryResponse r=attendanceReportService.getAttendanceSummary();
  // Assert
  assertEquals(3L,r.todayPresentEmployees()); assertEquals(3L,r.todayAbsentEmployees()); assertEquals(new BigDecimal("50.00"),r.attendanceRate()); verify(tenantService).getOrganizationId(); verify(shiftAssignmentRepository).countExpectedEmployees(id,EmployeeStatus.ACTIVE,today.atStartOfDay(),today.plusDays(1).atStartOfDay(),LeaveStatus.APPROVED,today); verify(organizationSettingsRepository).findByOrganizationId(id); verify(employeeRepository).countExpectedStandardEmployees(id,EmployeeStatus.ACTIVE,List.of(EmployeeWorkMode.STANDARD,EmployeeWorkMode.REMOTE),LeaveStatus.APPROVED,today,today.atStartOfDay(),today.plusDays(1).atStartOfDay()); verify(attendanceRepository).countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT); verifyNoMoreInteractions(tenantService,shiftAssignmentRepository,employeeRepository,organizationSettingsRepository,attendanceRepository);
 }
 @Test void getAttendanceSummary_shouldReturnZeroRate_whenNoActiveEmployees() {
  // Arrange
  UUID id=UUID.randomUUID(); LocalDate today=LocalDate.now(); when(tenantService.getOrganizationId()).thenReturn(id); when(shiftAssignmentRepository.countExpectedEmployees(id,EmployeeStatus.ACTIVE,today.atStartOfDay(),today.plusDays(1).atStartOfDay(),LeaveStatus.APPROVED,today)).thenReturn(0L); OrganizationSettings settings=mock(OrganizationSettings.class); when(organizationSettingsRepository.findByOrganizationId(id)).thenReturn(Optional.of(settings)); when(settings.getWorkingDays()).thenReturn(List.of(DayOfWeek.values())); when(employeeRepository.countExpectedStandardEmployees(id,EmployeeStatus.ACTIVE,List.of(EmployeeWorkMode.STANDARD,EmployeeWorkMode.REMOTE),LeaveStatus.APPROVED,today,today.atStartOfDay(),today.plusDays(1).atStartOfDay())).thenReturn(0L); when(attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT)).thenReturn(0L);
  // Act
  AttendanceSummaryResponse r=attendanceReportService.getAttendanceSummary();
  // Assert
  assertEquals(BigDecimal.ZERO,r.attendanceRate()); verify(tenantService).getOrganizationId(); verify(shiftAssignmentRepository).countExpectedEmployees(id,EmployeeStatus.ACTIVE,today.atStartOfDay(),today.plusDays(1).atStartOfDay(),LeaveStatus.APPROVED,today); verify(organizationSettingsRepository).findByOrganizationId(id); verify(employeeRepository).countExpectedStandardEmployees(id,EmployeeStatus.ACTIVE,List.of(EmployeeWorkMode.STANDARD,EmployeeWorkMode.REMOTE),LeaveStatus.APPROVED,today,today.atStartOfDay(),today.plusDays(1).atStartOfDay()); verify(attendanceRepository).countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT); verifyNoMoreInteractions(tenantService,shiftAssignmentRepository,employeeRepository,organizationSettingsRepository,attendanceRepository);
 }
}
