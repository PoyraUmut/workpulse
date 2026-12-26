package com.workpulse.report.service.impl;

import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.enums.EmployeeWorkMode;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.report.service.AttendanceReportService;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.stream.Collectors;
import java.util.UUID;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceReportServiceImpl implements AttendanceReportService {

    private final AttendanceRepository attendanceRepository;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final EmployeeRepository employeeRepository;
    private final OrganizationSettingsRepository organizationSettingsRepository;
    private final LeaveRepository leaveRepository;
    private final TenantService tenantService;
    private final BranchRepository branchRepository;
    private final DepartmentRepository departmentRepository;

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

        OrganizationSettings organizationSettings = organizationSettingsRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() -> new IllegalStateException("Organization settings not found."));

        long expectedStandardEmployees = organizationSettings.getWorkingDays().contains(today.getDayOfWeek())
                ? employeeRepository.countExpectedStandardEmployees(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        List.of(EmployeeWorkMode.STANDARD, EmployeeWorkMode.REMOTE),
                        LeaveStatus.APPROVED,
                        today,
                        today.atStartOfDay(),
                        today.plusDays(1).atStartOfDay()
                )
                : 0L;

        expectedEmployees += expectedStandardEmployees;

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
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public MonthlyWorkforcePlanResponse getMonthlyWorkforcePlan(YearMonth month, UUID branchId, UUID departmentId, EmployeeWorkMode workMode, UUID employeeId) {
        UUID organizationId = tenantService.getOrganizationId();
        if (branchId != null) {
            branchRepository.findByIdAndOrganizationId(branchId, organizationId)
                    .orElseThrow(() -> new IllegalArgumentException("Branch not found."));
        }
        if (departmentId != null) {
            departmentRepository.findByIdAndOrganizationId(departmentId, organizationId)
                    .orElseThrow(() -> new IllegalArgumentException("Department not found."));
        }
        if (employeeId != null) {
            employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)
                    .orElseThrow(() -> new IllegalArgumentException("Employee not found."));
        }
        List<EmployeeWorkMode> standardWorkModes = workMode == null
                ? List.of(EmployeeWorkMode.STANDARD, EmployeeWorkMode.REMOTE)
                : List.of(workMode);
        LocalDate startDate = month.atDay(1);
        LocalDate endDate = month.atEndOfMonth();
        LocalDateTime rangeStart = startDate.atStartOfDay();
        LocalDateTime rangeEnd = endDate.plusDays(1).atStartOfDay();

        OrganizationSettings settings = organizationSettingsRepository.findByOrganizationId(organizationId)
                .orElseThrow(() -> new IllegalStateException("Organization settings not found."));

        List<ShiftAssignment> assignments = shiftAssignmentRepository.findActiveAssignmentsInRange(
                organizationId, rangeStart, rangeEnd
        );
        List<Attendance> attendances = attendanceRepository.findAllByEmployeeOrganizationIdAndWorkDateBetween(
                organizationId, startDate, endDate
        );
        List<LeaveRequest> approvedLeaves = leaveRepository
                .findAllByEmployeeOrganizationIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        organizationId, LeaveStatus.APPROVED, endDate, startDate
                );

        Map<LocalDate, List<ShiftAssignment>> assignmentsByDate = assignments.stream()
                .filter(a -> a.getEmployee().getStatus() == EmployeeStatus.ACTIVE)
                .filter(a -> workMode == null || workMode == EmployeeWorkMode.SHIFT)
                .filter(a -> employeeId == null || employeeId.equals(a.getEmployee().getId()))
                .filter(a -> branchId == null || branchId.equals(a.getEmployee().getBranch().getId()))
                .filter(a -> departmentId == null || departmentId.equals(a.getEmployee().getDepartment().getId()))
                .collect(Collectors.groupingBy(a -> a.getStartAt().toLocalDate()));
        Map<LocalDate, List<Attendance>> attendanceByDate = attendances.stream()
                .filter(a -> workMode == null || workMode == a.getEmployee().getWorkMode())
                .filter(a -> employeeId == null || employeeId.equals(a.getEmployee().getId()))
                .filter(a -> branchId == null || branchId.equals(a.getEmployee().getBranch().getId()))
                .filter(a -> departmentId == null || departmentId.equals(a.getEmployee().getDepartment().getId()))
                .collect(Collectors.groupingBy(Attendance::getWorkDate));
        Map<LocalDate, List<LeaveRequest>> leavesByDate = new HashMap<>();
        for (LeaveRequest leave : approvedLeaves) {
            if (workMode != null && workMode != leave.getEmployee().getWorkMode()) {
                continue;
            }
            if (employeeId != null && !employeeId.equals(leave.getEmployee().getId())) {
                continue;
            }
            if (branchId != null && !branchId.equals(leave.getEmployee().getBranch().getId())) {
                continue;
            }
            if (departmentId != null && !departmentId.equals(leave.getEmployee().getDepartment().getId())) {
                continue;
            }
            LocalDate from = leave.getStartDate().isBefore(startDate) ? startDate : leave.getStartDate();
            LocalDate to = leave.getEndDate().isAfter(endDate) ? endDate : leave.getEndDate();
            for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
                leavesByDate.computeIfAbsent(date, ignored -> new ArrayList<>()).add(leave);
            }
        }

        long expectedEmployeeDays = 0;
        long presentEmployeeDays = 0;
        long absentEmployeeDays = 0;
        long leaveEmployeeDays = 0;
        long plannedMinutesTotal = 0;
        long actualMinutesTotal = 0;
        List<MonthlyWorkforcePlanResponse.DailyWorkforcePlan> dailyPlans = new ArrayList<>();
        LocalDate today = LocalDate.now();
        long standardMinutesPerDay = Math.max(0, Duration.between(
                settings.getWorkingHoursStart(), settings.getWorkingHoursEnd()
        ).toMinutes());

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            Set<UUID> leaveEmployeeIds = leavesByDate.getOrDefault(date, List.of()).stream()
                    .map(leave -> leave.getEmployee().getId())
                    .collect(Collectors.toSet());
            Set<UUID> shiftEmployeeIds = assignmentsByDate.getOrDefault(date, List.of()).stream()
                    .filter(a -> !leaveEmployeeIds.contains(a.getEmployee().getId()))
                    .map(a -> a.getEmployee().getId())
                    .collect(Collectors.toSet());

            long standardEmployees = 0;
            if ((workMode == null || workMode == EmployeeWorkMode.STANDARD || workMode == EmployeeWorkMode.REMOTE)
                    && settings.getWorkingDays().contains(date.getDayOfWeek())) {
                standardEmployees = employeeRepository.countExpectedStandardEmployeesInScope(
                        organizationId,
                        EmployeeStatus.ACTIVE,
                        List.of(EmployeeWorkMode.STANDARD, EmployeeWorkMode.REMOTE),
                        LeaveStatus.APPROVED,
                        date,
                        date.atStartOfDay(),
                        date.plusDays(1).atStartOfDay(),
                        branchId,
                        departmentId,
                        employeeId
                );
            }

            long expected = standardEmployees + shiftEmployeeIds.size();
            List<Attendance> dayAttendances = attendanceByDate.getOrDefault(date, List.of());
            long present = dayAttendances.stream()
                    .filter(a -> a.getStatus() == AttendanceStatus.PRESENT)
                    .map(a -> a.getEmployee().getId())
                    .distinct()
                    .count();
            long actualMinutes = dayAttendances.stream()
                    .mapToLong(a -> Math.max(0, a.getWorkingMinutes()))
                    .sum();

            long shiftMinutes = assignmentsByDate.getOrDefault(date, List.of()).stream()
                    .filter(a -> !leaveEmployeeIds.contains(a.getEmployee().getId()))
                    .mapToLong(a -> Math.max(0, Duration.between(a.getStartAt(), a.getEndAt()).toMinutes()
                            - (a.getBreakMinutes() == null ? 0 : a.getBreakMinutes())))
                    .sum();
            long plannedMinutes = shiftMinutes + standardEmployees * standardMinutesPerDay;
            boolean dayClosed = date.isBefore(today);
            long absent = dayClosed ? Math.max(0, expected - present) : 0;
            long gap = absent;
            long onLeave = leaveEmployeeIds.size();

            expectedEmployeeDays += expected;
            if (dayClosed) {
                presentEmployeeDays += Math.min(present, expected);
            }
            absentEmployeeDays += absent;
            leaveEmployeeDays += onLeave;
            plannedMinutesTotal += plannedMinutes;
            actualMinutesTotal += actualMinutes;

            dailyPlans.add(new MonthlyWorkforcePlanResponse.DailyWorkforcePlan(
                    date,
                    expected,
                    present,
                    absent,
                    onLeave,
                    gap,
                    BigDecimal.valueOf(plannedMinutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(actualMinutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP)
            ));
        }

        long completedEmployeeDays = presentEmployeeDays + absentEmployeeDays;
        BigDecimal attendanceRate = completedEmployeeDays == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(presentEmployeeDays).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(completedEmployeeDays), 2, RoundingMode.HALF_UP);

        return new MonthlyWorkforcePlanResponse(
                month,
                expectedEmployeeDays,
                presentEmployeeDays,
                absentEmployeeDays,
                leaveEmployeeDays,
                attendanceRate,
                BigDecimal.valueOf(plannedMinutesTotal).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP),
                BigDecimal.valueOf(actualMinutesTotal).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP),
                dailyPlans
        );
    }

}
