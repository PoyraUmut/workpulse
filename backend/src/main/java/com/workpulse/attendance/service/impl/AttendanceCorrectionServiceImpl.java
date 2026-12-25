package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.CreateAttendanceCorrectionRequest;
import com.workpulse.attendance.dto.response.AttendanceCorrectionResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.entity.AttendanceCorrectionRequest;
import com.workpulse.attendance.enums.AttendanceCorrectionStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.mapper.AttendanceCorrectionMapper;
import com.workpulse.attendance.repository.AttendanceCorrectionRepository;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.service.AttendanceCorrectionService;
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
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceCorrectionServiceImpl implements AttendanceCorrectionService {

    private final AttendanceCorrectionRepository correctionRepository;
    private final AttendanceRepository attendanceRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public AttendanceCorrectionResponse submit(CreateAttendanceCorrectionRequest request) {
        validateInterval(request.requestedCheckIn(), request.requestedCheckOut());
        Employee employee = getCurrentEmployee();
        Attendance attendance = attendanceRepository.findByIdAndEmployeeOrganizationId(
                request.attendanceId(), tenantService.getOrganizationId()
        ).filter(value -> value.getEmployee().getId().equals(employee.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));

        if (attendance.getCheckOut() == null || attendance.getBreakStartedAt() != null) {
            throw new BusinessException("Only completed attendance records can be corrected.");
        }
        if (!attendance.getWorkDate().equals(request.requestedCheckIn().toLocalDate())) {
            throw new BusinessException("The corrected check-in must remain on the original work date.");
        }
        if (correctionRepository.existsByAttendanceAndStatus(
                attendance.getId(), AttendanceCorrectionStatus.PENDING
        )) {
            throw new BusinessException("A pending correction request already exists for this attendance.");
        }

        AttendanceCorrectionRequest correction = new AttendanceCorrectionRequest();
        correction.setAttendance(attendance);
        correction.setEmployee(employee);
        correction.setOrganization(tenantService.getCurrentOrganization());
        correction.setRequestedCheckIn(request.requestedCheckIn());
        correction.setRequestedCheckOut(request.requestedCheckOut());
        correction.setReason(request.reason().trim());
        correction.setStatus(AttendanceCorrectionStatus.PENDING);

        AttendanceCorrectionRequest saved = correctionRepository.save(correction);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.SUBMIT,
                saved.getId(),
                "Attendance correction requested."
        );
        return AttendanceCorrectionMapper.toResponse(saved);
    }

    @Override
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    @Transactional(readOnly = true)
    public Page<AttendanceCorrectionResponse> findMine(Pageable pageable) {
        Employee employee = getCurrentEmployee();
        return correctionRepository.findAllForEmployee(
                employee.getId(), tenantService.getOrganizationId(), pageable
        ).map(AttendanceCorrectionMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional(readOnly = true)
    public Page<AttendanceCorrectionResponse> findPending(Pageable pageable) {
        UUID organizationId = tenantService.getOrganizationId();
        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            return correctionRepository.findPendingForManager(
                    manager.getId(), organizationId, AttendanceCorrectionStatus.PENDING, pageable
            ).map(AttendanceCorrectionMapper::toResponse);
        }
        return correctionRepository.findPendingForOrganization(
                organizationId, AttendanceCorrectionStatus.PENDING, pageable
        ).map(AttendanceCorrectionMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceCorrectionResponse approve(UUID requestId, String decisionNote) {
        AttendanceCorrectionRequest correction = getPendingRequestForDecision(requestId);
        Attendance attendance = correction.getAttendance();
        applyCorrection(attendance, correction);
        correction.setStatus(AttendanceCorrectionStatus.APPROVED);
        recordDecision(correction, decisionNote);
        AttendanceCorrectionRequest updated = correctionRepository.save(correction);
        attendanceRepository.save(attendance);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.APPROVE,
                updated.getId(),
                "Attendance correction approved."
        );
        notifyEmployee(
                updated.getEmployee(),
                "Puantaj düzeltme talebiniz onaylandı",
                "Puantaj kaydınız için düzeltme talebiniz onaylandı."
        );
        return AttendanceCorrectionMapper.toResponse(updated);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceCorrectionResponse reject(UUID requestId, String decisionNote) {
        AttendanceCorrectionRequest correction = getPendingRequestForDecision(requestId);
        correction.setStatus(AttendanceCorrectionStatus.REJECTED);
        recordDecision(correction, decisionNote);
        AttendanceCorrectionRequest updated = correctionRepository.save(correction);
        auditLogService.log(
                AuditModule.ATTENDANCE,
                AuditAction.REJECT,
                updated.getId(),
                "Attendance correction rejected."
        );
        notifyEmployee(
                updated.getEmployee(),
                "Puantaj düzeltme talebiniz reddedildi",
                "Puantaj kaydınız için düzeltme talebiniz reddedildi."
        );
        return AttendanceCorrectionMapper.toResponse(updated);
    }

    private void notifyEmployee(Employee employee, String title, String message) {
        userRepository.findByEmployee_IdAndOrganization_Id(
                employee.getId(),
                tenantService.getOrganizationId()
        ).ifPresent(user -> notificationService.create(
                new CreateNotificationRequest(title, message, NotificationType.ATTENDANCE, user.getId())
        ));
    }

    private void applyCorrection(Attendance attendance, AttendanceCorrectionRequest correction) {
        LocalDateTime checkIn = correction.getRequestedCheckIn();
        LocalDateTime checkOut = correction.getRequestedCheckOut();
        attendance.setCheckIn(checkIn);
        attendance.checkOut(checkOut);
        long elapsedMinutes = Duration.between(checkIn, checkOut).toMinutes();
        int actualBreakMinutes = attendance.getActualBreakMinutes() == null ? 0 : attendance.getActualBreakMinutes();
        int workingMinutes = (int) Math.max(0, elapsedMinutes - actualBreakMinutes);
        attendance.setWorkingMinutes(workingMinutes);

        int lateMinutes = 0;
        if (attendance.getScheduledStartAt() != null) {
            lateMinutes = (int) Math.max(0, Duration.between(attendance.getScheduledStartAt(), checkIn).toMinutes());
        }
        attendance.setLateMinutes(lateMinutes);
        int earlyDepartureMinutes = 0;
        if (attendance.getScheduledEndAt() != null) {
            earlyDepartureMinutes = (int) Math.max(0, Duration.between(checkOut, attendance.getScheduledEndAt()).toMinutes());
        }
        attendance.setEarlyDepartureMinutes(earlyDepartureMinutes);

        int overtimeMinutes = 0;
        if (attendance.getScheduledStartAt() != null && attendance.getScheduledEndAt() != null) {
            long scheduledMinutes = Duration.between(
                    attendance.getScheduledStartAt(), attendance.getScheduledEndAt()
            ).toMinutes() - (attendance.getScheduledBreakMinutes() == null ? 0 : attendance.getScheduledBreakMinutes());
            overtimeMinutes = (int) Math.max(0, workingMinutes - scheduledMinutes);
        }
        attendance.setOvertimeMinutes(overtimeMinutes);
        attendance.setOvertimeApprovalStatus(
                overtimeMinutes > 0 ? OvertimeApprovalStatus.PENDING : OvertimeApprovalStatus.NOT_APPLICABLE
        );
        attendance.setOvertimeDecidedByUserId(null);
        attendance.setOvertimeDecidedAt(null);
    }

    private AttendanceCorrectionRequest getPendingRequestForDecision(UUID requestId) {
        AttendanceCorrectionRequest correction = correctionRepository.findByIdAndOrganization(
                requestId, tenantService.getOrganizationId()
        ).filter(value -> value.getStatus() == AttendanceCorrectionStatus.PENDING)
                .orElseThrow(() -> new ResourceNotFoundException("Pending correction request not found."));
        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            Employee employee = correction.getEmployee();
            if (employee.getManager() == null || !manager.getId().equals(employee.getManager().getId())) {
                throw new ResourceNotFoundException("Pending correction request not found.");
            }
        }
        return correction;
    }

    private void recordDecision(AttendanceCorrectionRequest correction, String decisionNote) {
        correction.setDecidedByUserId(tenantService.getUserId());
        correction.setDecidedAt(LocalDateTime.now());
        if (decisionNote != null && decisionNote.length() > 500) {
            throw new BusinessException("Decision note cannot exceed 500 characters.");
        }
        if (decisionNote != null && !decisionNote.isBlank()) {
            correction.setDecisionNote(decisionNote.trim());
        }
    }

    private void validateInterval(LocalDateTime checkIn, LocalDateTime checkOut) {
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("Corrected check-out must be after check-in.");
        }
        if (Duration.between(checkIn, checkOut).toMinutes() > 24 * 60) {
            throw new BusinessException("Corrected attendance cannot exceed 24 hours.");
        }
        if (checkOut.isAfter(LocalDateTime.now())) {
            throw new BusinessException("Corrected attendance cannot end in the future.");
        }
    }

    private Employee getCurrentEmployee() {
        User user = userRepository.findByIdAndOrganization_Id(
                tenantService.getUserId(), tenantService.getOrganizationId()
        ).orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (user.getEmployee() == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }
        return user.getEmployee();
    }

    private Employee getCurrentManager() {
        Employee manager = getCurrentEmployee();
        if (!Boolean.TRUE.equals(manager.getIsManager())) {
            throw new BusinessException("The current user is not assigned as a manager.");
        }
        return manager;
    }
}