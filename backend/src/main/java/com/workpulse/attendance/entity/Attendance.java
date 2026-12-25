package com.workpulse.attendance.entity;

import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "attendances",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_employee_work_date",
                        columnNames = {"employee_id", "workDate"}
                )
        },
        indexes = {
                @Index(name = "idx_attendance_employee", columnList = "employee_id"),
                @Index(name = "idx_attendance_work_date", columnList = "workDate"),
                @Index(name = "idx_attendance_status", columnList = "status"),
                @Index(name = "idx_attendance_employee_date", columnList = "employee_id, workDate")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Attendance extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate workDate;

    @Column(nullable = false)
    private LocalDateTime checkIn;

    private LocalDateTime checkOut;

    private LocalDateTime scheduledStartAt;

    private LocalDateTime scheduledEndAt;

    private Integer scheduledBreakMinutes;

    @Column(nullable = false)
    private Integer actualBreakMinutes = 0;

    private LocalDateTime breakStartedAt;

    @Column(nullable = false)
    private Integer lateMinutes = 0;

    @Column(nullable = false)
    private Integer earlyDepartureMinutes = 0;

    @Column(nullable = false)
    private Integer workingMinutes = 0;

    @Column(nullable = false)
    private Integer overtimeMinutes = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OvertimeApprovalStatus overtimeApprovalStatus = OvertimeApprovalStatus.NOT_APPLICABLE;

    private UUID overtimeDecidedByUserId;

    private LocalDateTime overtimeDecidedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AttendanceStatus status;

    @Column(length = 500)
    private String notes;

    public boolean isCheckedOut() {
        return checkOut != null;
    }

    public void checkOut(LocalDateTime checkOut) {
        this.checkOut = checkOut;
    }
}