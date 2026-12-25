package com.workpulse.report.service.impl;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.service.AttendanceReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendanceReportServiceImpl implements AttendanceReportService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;

    @Override
    public AttendanceSummaryResponse getAttendanceSummary() {

        UUID organizationId = tenantService.getOrganizationId();

        long activeEmployees = employeeRepository.countByOrganizationIdAndStatus(
                organizationId,
                EmployeeStatus.ACTIVE
        );

        long todayPresentEmployees =
                attendanceRepository.countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        LocalDate.now(),
                        AttendanceStatus.PRESENT
                );

        long todayAbsentEmployees = Math.max(0, activeEmployees - todayPresentEmployees);

        BigDecimal attendanceRate;

        if (activeEmployees == 0) {
            attendanceRate = BigDecimal.ZERO;
        } else {
            attendanceRate = BigDecimal.valueOf(todayPresentEmployees)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            BigDecimal.valueOf(activeEmployees),
                            2,
                            RoundingMode.HALF_UP
                    );
        }

        return AttendanceSummaryResponse.builder()
                .todayPresentEmployees(todayPresentEmployees)
                .todayAbsentEmployees(todayAbsentEmployees)
                .attendanceRate(attendanceRate)
                .build();
    }
}