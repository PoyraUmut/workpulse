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
import com.workpulse.report.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardReportServiceImpl implements DashboardReportService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveRepository leaveRepository;
    private final AttendanceRepository attendanceRepository;
    private final PayrollRepository payrollRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardReportResponse getDashboardReport() {

        UUID organizationId = tenantService.getOrganizationId();

        YearMonth currentMonth = YearMonth.now();

        BigDecimal monthlyPayrollTotal =
                payrollRepository.getMonthlyPayrollTotal(
                        organizationId,
                        currentMonth.getYear(),
                        currentMonth.getMonthValue()
                );

        long totalEmployees = employeeRepository.countByOrganizationId(organizationId);

        long activeEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );

        long onLeaveEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ON_LEAVE
        );

        long inactiveEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.INACTIVE
        );

        long totalDepartments = departmentRepository.countByOrganizationId(organizationId);

        long pendingLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        );

        long approvedLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.APPROVED
        );

        long rejectedLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.REJECTED
        );

        long todayPresentEmployees = attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE,
                LocalDate.now(),
                AttendanceStatus.PRESENT
        );

        return DashboardReportResponse.builder()
                .totalEmployees(totalEmployees)
                .activeEmployees(activeEmployees)
                .onLeaveEmployees(onLeaveEmployees)
                .inactiveEmployees(inactiveEmployees)
                .totalDepartments(totalDepartments)
                .pendingLeaves(pendingLeaves)
                .approvedLeaves(approvedLeaves)
                .rejectedLeaves(rejectedLeaves)
                .todayPresentEmployees(todayPresentEmployees)
                .monthlyPayrollTotal(monthlyPayrollTotal)
                .build();
    }

}