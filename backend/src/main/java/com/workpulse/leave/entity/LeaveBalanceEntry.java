package com.workpulse.leave.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.leave.enums.LeaveLedgerEntryType;
import com.workpulse.organization.entity.Organization;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "leave_balance_entries",
        indexes = {
                @Index(name = "idx_leave_balance_employee_year", columnList = "employee_id, leave_year")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_leave_balance_leave_type", columnNames = {"leave_request_id", "entry_type", "leave_year"})
        }
)
@Getter
@Setter
@NoArgsConstructor
public class LeaveBalanceEntry extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "leave_year", nullable = false)
    private Integer leaveYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 20)
    private LeaveLedgerEntryType entryType;

    @Column(name = "days_delta", nullable = false)
    private Integer daysDelta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_request_id")
    private LeaveRequest leaveRequest;

    @Column(length = 255)
    private String description;
}
