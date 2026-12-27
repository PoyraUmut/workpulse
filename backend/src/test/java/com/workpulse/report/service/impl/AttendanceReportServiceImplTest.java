package com.workpulse.report.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.enums.EmployeeWorkMode;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceReportServiceImplTest {
 @Mock AttendanceRepository attendanceRepository; @Mock ShiftAssignmentRepository shiftAssignmentRepository; @Mock EmployeeRepository employeeRepository; @Mock OrganizationSettingsRepository organizationSettingsRepository; @Mock LeaveRepository leaveRepository; @Mock TenantService tenantService; @Mock BranchRepository branchRepository; @Mock DepartmentRepository departmentRepository; @InjectMocks AttendanceReportServiceImpl attendanceReportService;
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
 @Test void getMonthlyWorkforcePlan_shouldCombineStandardScheduleAndMonthlyTotals() {
  UUID id=UUID.randomUUID();
  YearMonth month=YearMonth.of(2026,2);
  LocalDate start=month.atDay(1);
  LocalDate end=month.atEndOfMonth();
  when(tenantService.getOrganizationId()).thenReturn(id);
  OrganizationSettings settings=mock(OrganizationSettings.class);
  when(organizationSettingsRepository.findByOrganizationId(id)).thenReturn(Optional.of(settings));
  when(settings.getWorkingDays()).thenReturn(List.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY));
  when(settings.getWorkingHoursStart()).thenReturn(LocalTime.of(9,0));
  when(settings.getWorkingHoursEnd()).thenReturn(LocalTime.of(17,0));
  when(shiftAssignmentRepository.findActiveAssignmentsInRange(id,start.atStartOfDay(),end.plusDays(1).atStartOfDay())).thenReturn(List.of());
  when(attendanceRepository.findAllByEmployeeOrganizationIdAndWorkDateBetween(id,start,end)).thenReturn(List.of());
  when(leaveRepository.findAllByEmployeeOrganizationIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(id,LeaveStatus.APPROVED,end,start)).thenReturn(List.of());
  when(employeeRepository.countExpectedStandardEmployeesInScope(eq(id),eq(EmployeeStatus.ACTIVE),eq(List.of(EmployeeWorkMode.STANDARD,EmployeeWorkMode.REMOTE)),eq(LeaveStatus.APPROVED),any(LocalDate.class),any(LocalDateTime.class),any(LocalDateTime.class),isNull(),isNull(),isNull())).thenReturn(2L);

  MonthlyWorkforcePlanResponse result=attendanceReportService.getMonthlyWorkforcePlan(month,null,null,null,null);

  assertEquals(28,result.days().size());
  assertEquals(40L,result.expectedEmployeeDays());
  assertEquals(40L,result.absentEmployeeDays());
  assertEquals(new BigDecimal("320.00"),result.plannedHours());
  assertEquals(new BigDecimal("0.00"),result.actualHours());
  assertEquals(new BigDecimal("0.00"),result.attendanceRate());
 }


 @Test void getMonthlyWorkforcePlan_shouldCountShiftAssignmentsForShiftEmployees() {
  UUID organizationId=UUID.randomUUID();
  UUID employeeId=UUID.randomUUID();
  YearMonth month=YearMonth.of(2026,2);
  LocalDate start=month.atDay(1);
  LocalDate end=month.atEndOfMonth();
  LocalDate shiftDate=LocalDate.of(2026,2,2);
  com.workpulse.employee.entity.Employee employee=mock(com.workpulse.employee.entity.Employee.class);
  com.workpulse.shift.entity.ShiftAssignment assignment=mock(com.workpulse.shift.entity.ShiftAssignment.class);
  when(tenantService.getOrganizationId()).thenReturn(organizationId);
  OrganizationSettings settings=mock(OrganizationSettings.class);
  when(organizationSettingsRepository.findByOrganizationId(organizationId)).thenReturn(Optional.of(settings));
  when(settings.getWorkingHoursStart()).thenReturn(LocalTime.of(9,0));
  when(settings.getWorkingHoursEnd()).thenReturn(LocalTime.of(17,0));
  when(settings.getWorkingDays()).thenReturn(List.of(DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY));
  when(shiftAssignmentRepository.findActiveAssignmentsInRange(organizationId,start.atStartOfDay(),end.plusDays(1).atStartOfDay())).thenReturn(List.of(assignment));
  when(attendanceRepository.findAllByEmployeeOrganizationIdAndWorkDateBetween(organizationId,start,end)).thenReturn(List.of());
  when(leaveRepository.findAllByEmployeeOrganizationIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(organizationId,LeaveStatus.APPROVED,end,start)).thenReturn(List.of());
  when(employee.getId()).thenReturn(employeeId);
  when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
  when(assignment.getEmployee()).thenReturn(employee);
  when(assignment.getStartAt()).thenReturn(shiftDate.atTime(9,0));
  when(assignment.getEndAt()).thenReturn(shiftDate.atTime(17,0));
  when(assignment.getBreakMinutes()).thenReturn(60);

  MonthlyWorkforcePlanResponse result=attendanceReportService.getMonthlyWorkforcePlan(month,null,null,EmployeeWorkMode.SHIFT,null);

  assertEquals(1L,result.expectedEmployeeDays());
  assertEquals(1L,result.absentEmployeeDays());
  assertEquals(new BigDecimal("7.00"),result.plannedHours());
  assertEquals(1L,result.days().get(1).expectedEmployees());
  assertEquals(1L,result.days().get(1).staffingGap());
 }
}
