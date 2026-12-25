package com.workpulse.report.service.impl;

import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.service.AttendanceReportService;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendanceReportServiceImpl implements AttendanceReportService {

    private final AttendanceRepository attendanceRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public AttendanceSummaryResponse getAttendanceSummary() {
        UUID organizationId = tenantService.getOrganizationId();
        LocalDate today = LocalDate.now();

        long expectedEmployees = shiftAssignmentRepository.countExpectedEmployees(
                organizationId,
                EmployeeStatus.ACTIVE,
                today.atStartOfDay(),
                today.plusDays(1).atStartOfDay(),
                LeaveStatus.APPROVED,
                today
        );

        long todayPresentEmployees = attendanceRepository
                .countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        today,
                        AttendanceStatus.PRESENT
                );

        long presentExpectedEmployees = Math.min(todayPresentEmployees, expectedEmployees);
        long todayAbsentEmployees = Math.max(0, expectedEmployees - presentExpectedEmployees);
        BigDecimal attendanceRate = expectedEmployees == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(presentExpectedEmployees)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(expectedEmployees), 2, RoundingMode.HALF_UP);

        return AttendanceSummaryResponse.builder()
                .todayPresentEmployees(todayPresentEmployees)
                .todayAbsentEmployees(todayAbsentEmployees)
                .attendanceRate(attendanceRate)
                .build();
    }
}
