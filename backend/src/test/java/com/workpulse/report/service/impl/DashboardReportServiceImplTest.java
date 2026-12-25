package com.workpulse.report.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.common.security.TenantService;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.report.dto.response.DashboardReportResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardReportServiceImplTest {
 @Mock EmployeeRepository employeeRepository; @Mock DepartmentRepository departmentRepository; @Mock LeaveRepository leaveRepository; @Mock AttendanceRepository attendanceRepository; @Mock PayrollRepository payrollRepository; @Mock TenantService tenantService; @InjectMocks DashboardReportServiceImpl dashboardReportService;
 @Test void getDashboardReport_shouldReturnCurrentOrganizationMetrics() {
  // Arrange
  UUID id=UUID.randomUUID(); YearMonth month=YearMonth.now(); LocalDate today=LocalDate.now(); BigDecimal payroll=new BigDecimal("1234.56"); when(tenantService.getOrganizationId()).thenReturn(id); when(payrollRepository.getMonthlyPayrollTotal(id,month.getYear(),month.getMonthValue())).thenReturn(payroll); when(employeeRepository.countByOrganizationId(id)).thenReturn(10L); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE)).thenReturn(7L); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.ON_LEAVE)).thenReturn(2L); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.INACTIVE)).thenReturn(1L); when(departmentRepository.countByOrganizationId(id)).thenReturn(3L); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.PENDING)).thenReturn(4L); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.APPROVED)).thenReturn(5L); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.REJECTED)).thenReturn(6L); when(attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT)).thenReturn(6L);
  // Act
  DashboardReportResponse r=dashboardReportService.getDashboardReport();
  // Assert
  assertEquals(10L,r.totalEmployees()); assertEquals(7L,r.activeEmployees()); assertEquals(2L,r.onLeaveEmployees()); assertEquals(1L,r.inactiveEmployees()); assertEquals(3L,r.totalDepartments()); assertEquals(4L,r.pendingLeaves()); assertEquals(5L,r.approvedLeaves()); assertEquals(6L,r.rejectedLeaves()); assertEquals(6L,r.todayPresentEmployees()); assertEquals(payroll,r.monthlyPayrollTotal()); verify(tenantService).getOrganizationId(); verify(payrollRepository).getMonthlyPayrollTotal(id,month.getYear(),month.getMonthValue()); verify(employeeRepository).countByOrganizationId(id); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ON_LEAVE); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.INACTIVE); verify(departmentRepository).countByOrganizationId(id); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.PENDING); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.APPROVED); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(id,LeaveStatus.REJECTED); verify(attendanceRepository).countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(id,EmployeeStatus.ACTIVE,today,AttendanceStatus.PRESENT); verifyNoMoreInteractions(tenantService,payrollRepository,employeeRepository,departmentRepository,leaveRepository,attendanceRepository);
 }
}
