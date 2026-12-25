package com.workpulse.report.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceReportServiceImplTest {
 @Mock AttendanceRepository attendanceRepository; @Mock EmployeeRepository employeeRepository; @Mock TenantService tenantService; @InjectMocks AttendanceReportServiceImpl attendanceReportService;
 @Test void getAttendanceSummary_shouldCalculateRateAndClampAbsences() {
  // Arrange
  UUID id=UUID.randomUUID(); LocalDate today=LocalDate.now(); when(tenantService.getOrganizationId()).thenReturn(id); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE)).thenReturn(4L); when(attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT)).thenReturn(3L);
  // Act
  AttendanceSummaryResponse r=attendanceReportService.getAttendanceSummary();
  // Assert
  assertEquals(3L,r.todayPresentEmployees()); assertEquals(1L,r.todayAbsentEmployees()); assertEquals(new BigDecimal("75.00"),r.attendanceRate()); verify(tenantService).getOrganizationId(); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE); verify(attendanceRepository).countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT); verifyNoMoreInteractions(tenantService,employeeRepository,attendanceRepository);
 }
 @Test void getAttendanceSummary_shouldReturnZeroRate_whenNoActiveEmployees() {
  // Arrange
  UUID id=UUID.randomUUID(); LocalDate today=LocalDate.now(); when(tenantService.getOrganizationId()).thenReturn(id); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE)).thenReturn(0L); when(attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT)).thenReturn(0L);
  // Act
  AttendanceSummaryResponse r=attendanceReportService.getAttendanceSummary();
  // Assert
  assertEquals(BigDecimal.ZERO,r.attendanceRate()); verify(tenantService).getOrganizationId(); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE); verify(attendanceRepository).countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT); verifyNoMoreInteractions(tenantService,employeeRepository,attendanceRepository);
 }
}
