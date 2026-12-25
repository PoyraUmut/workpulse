package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.request.RecoverAttendanceRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.mapper.AttendanceMapper;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.service.AttendanceService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final LeaveRepository leaveRepository;

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public AttendanceResponse checkIn(CheckInRequest request) {

        log.info("Employee check-in requested. Employee Id: {}", request.employeeId());

        Employee employee = getEmployeeById(request.employeeId());
        assertCanRecordAttendance(employee);

        LocalDate workDate = LocalDate.now();
        boolean onApprovedLeave = leaveRepository.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                employee.getId(), List.of(LeaveStatus.APPROVED), workDate, workDate
        );
        if (onApprovedLeave) {
            throw new BusinessException("Employee has approved leave for today.");
        }

        if (attendanceRepository.existsByEmployeeAndWorkDate(employee, workDate)) {
            log.warn(
                    "Check-in failed. Attendance already exists for today. Employee Id: {}",
                    employee.getId()
            );
            throw new BusinessException("Attendance has already been recorded for today.");
        }

        Attendance attendance = AttendanceMapper.toEntity(employee);
        LocalDateTime checkIn = LocalDateTime.now();
        attendance.setCheckIn(checkIn);
        attendance.setWorkDate(checkIn.toLocalDate());

        UUID organizationId = tenantService.getOrganizationId();
        shiftAssignmentRepository.findMatchingAssignment(
                employee.getId(), organizationId, checkIn
        ).or(() -> shiftAssignmentRepository.findUpcomingAssignment(
                employee.getId(), organizationId, checkIn, checkIn.plusHours(4)
        )).ifPresent(assignment -> applyScheduledShift(attendance, assignment, checkIn));

        Attendance savedAttendance = attendanceRepository.save(attendance);

        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.CHECK_IN,
                savedAttendance.getId(),
                "Employee checked in: " + employee.getEmail()
        );

        log.info(
                "Check-in completed successfully. Attendance Id: {}",
                savedAttendance.getId()
        );

        return AttendanceMapper.toResponse(savedAttendance);
    }

    @Override
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public AttendanceResponse checkInForCurrentEmployee() {
        return checkIn(new CheckInRequest(getCurrentEmployee().getId()));
    }

    @Override
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public AttendanceResponse checkOutForCurrentEmployee() {
        return checkOut(new CheckOutRequest(getCurrentEmployee().getId()));
    }

    @Override
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public AttendanceResponse startBreakForCurrentEmployee() {
        Attendance attendance = getOpenAttendance(getCurrentEmployee());
        if (attendance.getBreakStartedAt() != null) {
            throw new BusinessException("A break is already in progress.");
        }
        attendance.setBreakStartedAt(LocalDateTime.now());
        Attendance updated = attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.UPDATE,
                updated.getId(),
                "Employee started a break."
        );
        return AttendanceMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public AttendanceResponse endBreakForCurrentEmployee() {
        Attendance attendance = getOpenAttendance(getCurrentEmployee());
        LocalDateTime breakStartedAt = attendance.getBreakStartedAt();
        if (breakStartedAt == null) {
            throw new BusinessException("There is no active break to end.");
        }
        long breakMinutes = Duration.between(breakStartedAt, LocalDateTime.now()).toMinutes();
        int recordedBreakMinutes = attendance.getActualBreakMinutes() == null ? 0 : attendance.getActualBreakMinutes();
        attendance.setActualBreakMinutes(recordedBreakMinutes + (int) Math.max(0, breakMinutes));
        attendance.setBreakStartedAt(null);
        Attendance updated = attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.UPDATE,
                updated.getId(),
                "Employee ended a break."
        );
        return AttendanceMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public AttendanceResponse checkOut(CheckOutRequest request) {

        log.info("Employee check-out requested. Employee Id: {}", request.employeeId());

        Employee employee = getEmployeeById(request.employeeId());
        assertCanRecordAttendance(employee);

        Attendance attendance = attendanceRepository
                .findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)
                .orElseThrow(() -> {

                    log.warn(
                            "Attendance not found for today. Employee Id: {}",
                            employee.getId()
                    );

                    return new ResourceNotFoundException(
                            "Attendance record not found for today."
                    );
                });

        if (attendance.isCheckedOut()) {

            log.warn(
                    "Check-out failed. Employee already checked out. Employee Id: {}",
                    employee.getId()
            );

            throw new BusinessException(
                    "Employee has already checked out today."
            );
        }

        if (attendance.getBreakStartedAt() != null) {
            throw new BusinessException("End the active break before checking out.");
        }

        LocalDateTime checkOut = LocalDateTime.now();
        attendance.checkOut(checkOut);

        long elapsedMinutes = Duration.between(attendance.getCheckIn(), checkOut).toMinutes();
        int recordedBreakMinutes = attendance.getActualBreakMinutes() == null ? 0 : attendance.getActualBreakMinutes();
        int workingMinutes = (int) Math.max(0, elapsedMinutes - recordedBreakMinutes);
        attendance.setWorkingMinutes(workingMinutes);

        int overtimeMinutes = 0;
        if (attendance.getScheduledStartAt() != null && attendance.getScheduledEndAt() != null) {
            long scheduledMinutes = Duration.between(
                    attendance.getScheduledStartAt(), attendance.getScheduledEndAt()
            ).toMinutes() - (attendance.getScheduledBreakMinutes() == null ? 0 : attendance.getScheduledBreakMinutes());
            overtimeMinutes = (int) Math.max(0, workingMinutes - scheduledMinutes);
        }
        attendance.setOvertimeMinutes(overtimeMinutes);
        int earlyDepartureMinutes = attendance.getScheduledEndAt() == null ? 0
                : (int) Math.max(0, Duration.between(checkOut, attendance.getScheduledEndAt()).toMinutes());
        attendance.setEarlyDepartureMinutes(earlyDepartureMinutes);
        attendance.setOvertimeApprovalStatus(overtimeMinutes > 0 ? OvertimeApprovalStatus.PENDING : OvertimeApprovalStatus.NOT_APPLICABLE);

        Attendance updatedAttendance = attendanceRepository.save(attendance);

        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.CHECK_OUT,
                updatedAttendance.getId(),
                "Employee checked out: " + employee.getEmail()
        );

        log.info(
                "Check-out completed successfully. Attendance Id: {}",
                updatedAttendance.getId()
        );

        return AttendanceMapper.toResponse(updatedAttendance);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceResponse recoverOpenAttendance(UUID attendanceId, RecoverAttendanceRequest request) {
        Attendance attendance = getAttendanceForOvertimeDecision(attendanceId);
        if (attendance.isCheckedOut()) {
            throw new BusinessException("Only open attendance records can be recovered.");
        }

        LocalDateTime checkIn = attendance.getCheckIn();
        LocalDateTime checkOut = request.checkOutAt();
        LocalDateTime now = LocalDateTime.now();
        if (!checkOut.isAfter(checkIn) || checkOut.isAfter(now)
                || Duration.between(checkIn, checkOut).compareTo(Duration.ofHours(24)) > 0) {
            throw new BusinessException("Recovery check-out must be after check-in, in the past, and within 24 hours.");
        }

        LocalDateTime breakStartedAt = attendance.getBreakStartedAt();
        int recordedBreakMinutes = attendance.getActualBreakMinutes() == null ? 0 : attendance.getActualBreakMinutes();
        if (breakStartedAt != null) {
            LocalDateTime breakEndedAt = request.breakEndedAt();
            if (breakEndedAt == null || !breakEndedAt.isAfter(breakStartedAt)
                    || breakEndedAt.isAfter(checkOut) || breakEndedAt.isAfter(now)) {
                throw new BusinessException("A valid break end time is required for the active break.");
            }
            long recoveredBreakMinutes = Duration.between(breakStartedAt, breakEndedAt).toMinutes();
            attendance.setActualBreakMinutes(recordedBreakMinutes + (int) Math.max(0, recoveredBreakMinutes));
            attendance.setBreakStartedAt(null);
        } else if (request.breakEndedAt() != null) {
            throw new BusinessException("There is no active break to recover.");
        }

        attendance.checkOut(checkOut);
        long elapsedMinutes = Duration.between(checkIn, checkOut).toMinutes();
        int actualBreakMinutes = attendance.getActualBreakMinutes() == null ? 0 : attendance.getActualBreakMinutes();
        int workingMinutes = (int) Math.max(0, elapsedMinutes - actualBreakMinutes);
        attendance.setWorkingMinutes(workingMinutes);

        int overtimeMinutes = 0;
        if (attendance.getScheduledStartAt() != null && attendance.getScheduledEndAt() != null) {
            long scheduledMinutes = Duration.between(
                    attendance.getScheduledStartAt(), attendance.getScheduledEndAt()
            ).toMinutes() - (attendance.getScheduledBreakMinutes() == null ? 0 : attendance.getScheduledBreakMinutes());
            overtimeMinutes = (int) Math.max(0, workingMinutes - scheduledMinutes);
        }
        attendance.setOvertimeMinutes(overtimeMinutes);
        int earlyDepartureMinutes = attendance.getScheduledEndAt() == null ? 0
                : (int) Math.max(0, Duration.between(checkOut, attendance.getScheduledEndAt()).toMinutes());
        attendance.setEarlyDepartureMinutes(earlyDepartureMinutes);
        attendance.setOvertimeApprovalStatus(
                overtimeMinutes > 0 ? OvertimeApprovalStatus.PENDING : OvertimeApprovalStatus.NOT_APPLICABLE
        );

        Attendance updated = attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.CHECK_OUT,
                updated.getId(),
                "Open attendance recovered. Check-out: " + checkOut + ", break end: " + request.breakEndedAt()
        );
        return AttendanceMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceResponse approveOvertime(UUID attendanceId) {
        Attendance attendance = getAttendanceForOvertimeDecision(attendanceId);
        if (attendance.getOvertimeApprovalStatus() != OvertimeApprovalStatus.PENDING) {
            throw new BusinessException("Only pending overtime can be approved.");
        }
        attendance.setOvertimeApprovalStatus(OvertimeApprovalStatus.APPROVED);
        attendance.setOvertimeDecidedByUserId(tenantService.getUserId());
        attendance.setOvertimeDecidedAt(LocalDateTime.now());
        Attendance updated = attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.APPROVE,
                updated.getId(),
                "Overtime approved for attendance."
        );
        return AttendanceMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceResponse rejectOvertime(UUID attendanceId) {
        Attendance attendance = getAttendanceForOvertimeDecision(attendanceId);
        if (attendance.getOvertimeApprovalStatus() != OvertimeApprovalStatus.PENDING) {
            throw new BusinessException("Only pending overtime can be rejected.");
        }
        attendance.setOvertimeApprovalStatus(OvertimeApprovalStatus.REJECTED);
        attendance.setOvertimeDecidedByUserId(tenantService.getUserId());
        attendance.setOvertimeDecidedAt(LocalDateTime.now());
        Attendance updated = attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.REJECT,
                updated.getId(),
                "Overtime rejected for attendance."
        );
        return AttendanceMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public Page<AttendanceResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching attendance records. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        UUID organizationId = tenantService.getOrganizationId();
        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            return attendanceRepository.findAllByEmployee_Manager_IdAndEmployee_Organization_Id(
                    manager.getId(), organizationId, pageable
            ).map(AttendanceMapper::toResponse);
        }
        return attendanceRepository.findAllByEmployeeOrganizationId(organizationId, pageable)
                .map(AttendanceMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Page<AttendanceResponse> findForCurrentEmployee(Pageable pageable) {
        Employee employee = getCurrentEmployee();
        return attendanceRepository.findAllByEmployeeIdAndEmployeeOrganizationId(
                employee.getId(), tenantService.getOrganizationId(), pageable
        ).map(AttendanceMapper::toResponse);
    }

    private Attendance getAttendanceForOvertimeDecision(UUID attendanceId) {
        Attendance attendance = attendanceRepository.findByIdAndEmployeeOrganizationId(
                attendanceId, tenantService.getOrganizationId()
        ).orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            Employee employee = attendance.getEmployee();
            if (employee.getManager() == null || !manager.getId().equals(employee.getManager().getId())) {
                throw new ResourceNotFoundException("Attendance record not found.");
            }
        }
        return attendance;
    }

    private Attendance getOpenAttendance(Employee employee) {
        return attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)
                .orElseThrow(() -> new ResourceNotFoundException("Open attendance record not found."));
    }

    private void applyScheduledShift(
            Attendance attendance,
            ShiftAssignment assignment,
            LocalDateTime checkIn
    ) {
        attendance.setScheduledStartAt(assignment.getStartAt());
        attendance.setScheduledEndAt(assignment.getEndAt());
        attendance.setScheduledBreakMinutes(assignment.getBreakMinutes() == null ? assignment.getShift().getBreakMinutes() : assignment.getBreakMinutes());
        long lateMinutes = Duration.between(assignment.getStartAt(), checkIn).toMinutes();
        attendance.setLateMinutes((int) Math.max(0, lateMinutes));
    }

    private Employee getCurrentEmployee() {
        User currentUser = userRepository.findByIdAndOrganization_Id(
                tenantService.getUserId(), tenantService.getOrganizationId()
        ).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (currentUser.getEmployee() == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }
        return currentUser.getEmployee();
    }

    private Employee getCurrentManager() {
        Employee employee = getCurrentEmployee();
        if (!Boolean.TRUE.equals(employee.getIsManager())) {
            throw new BusinessException("The current user is not assigned as a manager.");
        }
        return employee;
    }

    private void assertCanRecordAttendance(Employee employee) {
        UserRole role = tenantService.getRole();
        if (role != UserRole.EMPLOYEE && role != UserRole.MANAGER) {
            return;
        }
        User currentUser = userRepository.findByIdAndOrganization_Id(
                tenantService.getUserId(),
                tenantService.getOrganizationId()
        ).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (currentUser.getEmployee() == null || !currentUser.getEmployee().getId().equals(employee.getId())) {
            throw new ResourceNotFoundException("Employee not found.");
        }
    }

    private Employee getEmployeeById(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        return employeeRepository
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> {

                    log.warn("Employee not found. Id: {}", id);

                    return new ResourceNotFoundException("Employee not found.");
                });
    }

}