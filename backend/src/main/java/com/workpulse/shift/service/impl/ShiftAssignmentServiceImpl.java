package com.workpulse.shift.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.UpdateShiftAssignmentRequest;
import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import com.workpulse.shift.entity.Shift;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.shift.mapper.ShiftAssignmentMapper;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.shift.repository.ShiftRepository;
import com.workpulse.shift.service.ShiftAssignmentService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ShiftAssignmentServiceImpl implements ShiftAssignmentService {

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftRepository shiftRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<ShiftAssignmentResponse> assign(CreateShiftAssignmentRequest request) {
        validateRequest(request);

        UUID organizationId = tenantService.getOrganizationId();
        Employee employee = employeeRepository.findByIdAndOrganizationId(request.employeeId(), organizationId)
                .filter(value -> value.getStatus() == EmployeeStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active employee not found."));
        assertCanManageEmployee(employee);

        Shift shift = shiftRepository.findByIdAndOrganization_Id(request.shiftId(), organizationId)
                .filter(value -> Boolean.TRUE.equals(value.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Active shift not found."));

        List<LocalDateTime> occurrenceStarts = resolveOccurrenceStarts(request);
        long durationMinutes = ChronoUnit.MINUTES.between(request.startAt(), request.endAt());
        List<ShiftAssignment> assignments = new ArrayList<>();

        for (LocalDateTime occurrenceStart : occurrenceStarts) {
            LocalDateTime occurrenceEnd = occurrenceStart.plusMinutes(durationMinutes);
            if (shiftAssignmentRepository.existsOverlappingAssignment(
                    employee.getId(), organizationId, occurrenceStart, occurrenceEnd
            )) {
                throw new BusinessException("The employee already has an overlapping shift assignment.");
            }

            ShiftAssignment assignment = new ShiftAssignment();
            assignment.setEmployee(employee);
            assignment.setShift(shift);
            assignment.setOrganization(tenantService.getCurrentOrganization());
            assignment.setStartAt(occurrenceStart);
            assignment.setEndAt(occurrenceEnd);
            assignment.setActive(true);
            assignments.add(assignment);
        }

        List<ShiftAssignment> savedAssignments;
        try {
            savedAssignments = shiftAssignmentRepository.saveAllAndFlush(assignments);
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlapViolation(exception);
        }
        for (ShiftAssignment assignment : savedAssignments) {
            auditLogService.log(
                    AuditModule.SHIFT,
                    AuditAction.CREATE,
                    assignment.getId(),
                    "Shift assigned to " + employee.getFullName()
            );
        }
        notifyEmployee(
                employee,
                "Yeni vardiya ataması",
                shift.getName() + " vardiyası " + savedAssignments.size()
                        + " tarih için planlandı. İlk vardiya: " + savedAssignments.get(0).getStartAt()
        );

        return savedAssignments.stream().map(ShiftAssignmentMapper::toResponse).toList();
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ShiftAssignmentResponse update(UUID assignmentId, UpdateShiftAssignmentRequest request) {
        ShiftAssignment existing = getManageableFutureAssignment(assignmentId);
        validateUpdatedInterval(request.startAt(), request.endAt());

        UUID organizationId = tenantService.getOrganizationId();
        Shift shift = shiftRepository.findByIdAndOrganization_Id(request.shiftId(), organizationId)
                .filter(value -> Boolean.TRUE.equals(value.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Active shift not found."));

        if (shiftAssignmentRepository.existsOverlappingAssignmentExcludingId(
                existing.getId(), existing.getEmployee().getId(), organizationId,
                request.startAt(), request.endAt()
        )) {
            throw new BusinessException("The employee already has an overlapping shift assignment.");
        }

        existing.setActive(false);
        shiftAssignmentRepository.saveAndFlush(existing);

        ShiftAssignment replacement = new ShiftAssignment();
        replacement.setEmployee(existing.getEmployee());
        replacement.setShift(shift);
        replacement.setOrganization(existing.getOrganization());
        replacement.setStartAt(request.startAt());
        replacement.setEndAt(request.endAt());
        replacement.setActive(true);
        ShiftAssignment saved;
        try {
            saved = shiftAssignmentRepository.saveAndFlush(replacement);
        } catch (DataIntegrityViolationException exception) {
            throw translateOverlapViolation(exception);
        }

        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.UPDATE,
                existing.getId(),
                "Future shift assignment superseded by a replacement."
        );
        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.CREATE,
                saved.getId(),
                "Future shift assignment replacement created."
        );
        notifyEmployee(
                saved.getEmployee(),
                "Vardiyanız güncellendi",
                shift.getName() + " vardiyası " + saved.getStartAt() + " - " + saved.getEndAt()
                        + " olarak güncellendi."
        );
        return ShiftAssignmentMapper.toResponse(saved);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public void cancel(UUID assignmentId) {
        ShiftAssignment assignment = getManageableFutureAssignment(assignmentId);
        assignment.setActive(false);
        ShiftAssignment saved = shiftAssignmentRepository.save(assignment);
        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.UPDATE,
                saved.getId(),
                "Future shift assignment cancelled."
        );
        notifyEmployee(
                saved.getEmployee(),
                "Vardiyanız iptal edildi",
                saved.getStartAt() + " tarihli vardiya atamanız iptal edildi."
        );
    }

    private void notifyEmployee(Employee employee, String title, String message) {
        userRepository.findByEmployee_IdAndOrganization_Id(
                employee.getId(),
                tenantService.getOrganizationId()
        ).ifPresent(user -> notificationService.create(
                new CreateNotificationRequest(title, message, NotificationType.SHIFT, user.getId())
        ));
    }

    private BusinessException translateOverlapViolation(DataIntegrityViolationException exception) {
        String causeMessage = String.valueOf(exception.getMostSpecificCause().getMessage());
        if (causeMessage.contains("ex_shift_assignment_no_active_overlap")) {
            return new BusinessException("The employee already has an overlapping shift assignment.");
        }
        throw exception;
    }

    private ShiftAssignment getManageableFutureAssignment(UUID assignmentId) {
        ShiftAssignment assignment = shiftAssignmentRepository.findByIdAndOrganization_Id(
                assignmentId, tenantService.getOrganizationId()
        ).filter(value -> Boolean.TRUE.equals(value.getActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Active shift assignment not found."));
        assertCanManageEmployee(assignment.getEmployee());
        if (!assignment.getStartAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Only future shift assignments can be changed or cancelled.");
        }
        return assignment;
    }

    private void validateUpdatedInterval(LocalDateTime startAt, LocalDateTime endAt) {
        if (startAt == null || endAt == null || !startAt.isAfter(LocalDateTime.now())
                || !endAt.isAfter(startAt)) {
            throw new BusinessException("Updated shift times must be valid and in the future.");
        }
        if (ChronoUnit.MINUTES.between(startAt, endAt) > 24 * 60) {
            throw new BusinessException("A shift assignment cannot exceed 24 hours.");
        }
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    @Transactional(readOnly = true)
    public Page<ShiftAssignmentResponse> findMine(Pageable pageable) {
        Employee employee = getCurrentEmployee();
        return shiftAssignmentRepository.findAllForEmployee(
                employee.getId(), tenantService.getOrganizationId(), pageable
        ).map(ShiftAssignmentMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    @Transactional(readOnly = true)
    public Page<ShiftAssignmentResponse> findForEmployee(UUID employeeId, Pageable pageable) {
        UUID organizationId = tenantService.getOrganizationId();
        Employee employee = employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found."));
        assertCanManageEmployee(employee);
        return shiftAssignmentRepository.findAllForEmployee(employee.getId(), organizationId, pageable)
                .map(ShiftAssignmentMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<ShiftAssignmentResponse> findAll(Pageable pageable) {
        return shiftAssignmentRepository.findAllForOrganization(
                tenantService.getOrganizationId(), pageable
        ).map(ShiftAssignmentMapper::toResponse);
    }

    private void validateRequest(CreateShiftAssignmentRequest request) {
        if (!request.endAt().isAfter(request.startAt())) {
            throw new BusinessException("Shift end must be after shift start.");
        }

        long durationMinutes = ChronoUnit.MINUTES.between(request.startAt(), request.endAt());
        if (durationMinutes > 24 * 60) {
            throw new BusinessException("A shift assignment cannot exceed 24 hours.");
        }

        boolean recurring = request.repeatDays() != null && !request.repeatDays().isEmpty();
        if (recurring && request.repeatUntil() == null) {
            throw new BusinessException("Repeat end date is required for recurring assignments.");
        }
        if (!recurring && request.repeatUntil() != null) {
            throw new BusinessException("Repeat days are required when a repeat end date is provided.");
        }
        if (recurring) {
            LocalDate startDate = request.startAt().toLocalDate();
            if (request.repeatUntil().isBefore(startDate)) {
                throw new BusinessException("Repeat end date cannot be before the first shift date.");
            }
            if (ChronoUnit.DAYS.between(startDate, request.repeatUntil()) > 90) {
                throw new BusinessException("Recurring assignments can cover at most 90 days.");
            }
        }
    }

    private List<LocalDateTime> resolveOccurrenceStarts(CreateShiftAssignmentRequest request) {
        if (request.repeatDays() == null || request.repeatDays().isEmpty()) {
            return List.of(request.startAt());
        }

        List<LocalDateTime> starts = new ArrayList<>();
        LocalDate date = request.startAt().toLocalDate();
        while (!date.isAfter(request.repeatUntil())) {
            if (request.repeatDays().contains(date.getDayOfWeek())) {
                starts.add(LocalDateTime.of(date, request.startAt().toLocalTime()));
            }
            date = date.plusDays(1);
        }
        if (starts.isEmpty()) {
            throw new BusinessException("No dates match the selected recurring weekdays.");
        }
        return starts;
    }

    private void assertCanManageEmployee(Employee employee) {
        if (tenantService.getRole() != UserRole.MANAGER) {
            return;
        }
        Employee manager = getCurrentEmployee();
        if (!Boolean.TRUE.equals(manager.getIsManager())
                || employee.getManager() == null
                || !manager.getId().equals(employee.getManager().getId())) {
            throw new ResourceNotFoundException("Employee not found.");
        }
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
}