package com.workpulse.dashboard.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.audit.repository.AuditLogRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.dashboard.dto.DashboardActivityResponse;
import com.workpulse.dashboard.dto.DashboardResponse;
import com.workpulse.dashboard.service.DashboardService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final EmployeeRepository employeeRepository;
    private final LeaveRepository leaveRepository;
    private final AttendanceRepository attendanceRepository;
    private final AuditLogRepository auditLogRepository;
    private final TenantService tenantService;

    @Override
    public DashboardResponse getDashboard() {

        UUID organizationId = tenantService.getOrganizationId();
        LocalDate today = LocalDate.now();

        long activeEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );

        long todayPresentEmployees = attendanceRepository
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                );

        long pendingLeaveRequests = leaveRepository
                .countByEmployeeOrganizationIdAndStatus(
                        organizationId,
                        LeaveStatus.PENDING
                );

        long todayAbsentEmployees = Math.max(
                0,
                activeEmployees - todayPresentEmployees
        );

        return new DashboardResponse(
                activeEmployees,
                todayPresentEmployees,
                pendingLeaveRequests,
                todayAbsentEmployees,
                auditLogRepository.findTop5ByOrganizationIdOrderByCreatedAtDesc(
                                organizationId
                        )
                        .stream()
                        .map(auditLog -> new DashboardActivityResponse(
                                auditLog.getModule(),
                                auditLog.getAction(),
                                auditLog.getCreatedAt()
                        ))
                        .toList()
        );
    }
}
