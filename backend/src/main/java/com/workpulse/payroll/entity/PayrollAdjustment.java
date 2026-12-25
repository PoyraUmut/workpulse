package com.workpulse.payroll.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import com.workpulse.payroll.enums.PayrollAdjustmentStatus;
import com.workpulse.payroll.enums.PayrollAdjustmentType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payroll_adjustments", indexes = {
        @Index(name = "idx_payroll_adjustment_target", columnList = "employee_id, adjustment_period, status")
})
@Getter
@Setter
@NoArgsConstructor
public class PayrollAdjustment extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "original_payroll_id", nullable = false)
    private Payroll originalPayroll;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "adjustment_period", nullable = false)
    private LocalDate adjustmentPeriod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollAdjustmentType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollAdjustmentStatus status;

    private UUID createdByUserId;

    private UUID decidedByUserId;

    private LocalDateTime decidedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applied_payroll_id")
    private Payroll appliedPayroll;
}
