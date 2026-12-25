package com.workpulse.payroll.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.organization.entity.Organization;
import com.workpulse.payroll.enums.PayrollPeriodStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "payroll_periods",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_payroll_period_organization",
                columnNames = {"organization_id", "period_year", "period_month"}
        ),
        indexes = @Index(name = "idx_payroll_period_org_status", columnList = "organization_id, status")
)
@Getter
@Setter
@NoArgsConstructor
public class PayrollPeriod extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "period_year", nullable = false)
    private Integer year;

    @Column(name = "period_month", nullable = false)
    private Integer month;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PayrollPeriodStatus status = PayrollPeriodStatus.OPEN;

    private LocalDateTime closedAt;

    private UUID closedByUserId;
}
