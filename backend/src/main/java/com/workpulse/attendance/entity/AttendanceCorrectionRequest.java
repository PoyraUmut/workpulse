package com.workpulse.attendance.entity;

import com.workpulse.attendance.enums.AttendanceCorrectionStatus;
import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_correction_requests")
@Getter
@Setter
@NoArgsConstructor
public class AttendanceCorrectionRequest extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attendance_id", nullable = false)
    private Attendance attendance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false)
    private LocalDateTime requestedCheckIn;

    @Column(nullable = false)
    private LocalDateTime requestedCheckOut;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AttendanceCorrectionStatus status = AttendanceCorrectionStatus.PENDING;

    private UUID decidedByUserId;

    private LocalDateTime decidedAt;

    @Column(length = 500)
    private String decisionNote;
}