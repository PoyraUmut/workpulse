package com.workpulse.subscription.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.organization.entity.Organization;
import com.workpulse.subscription.enums.BillingPeriod;
import com.workpulse.subscription.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "subscription_payments")
@Getter
@Setter
@NoArgsConstructor
public class SubscriptionPayment extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillingPeriod billingPeriod;

    @Column(nullable = false, length = 30)
    private String planCode;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 100)
    private String transferReference;

    @Column(length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(precision = 12, scale = 2)
    private BigDecimal verifiedAmount;

    @Column(length = 500)
    private String reviewNote;

    private UUID reviewedBy;

    private LocalDateTime reviewedAt;

    private LocalDateTime periodStart;

    private LocalDateTime periodEnd;

    private Integer employeeCountSnapshot;

    private LocalDateTime employeeCountCapturedAt;
}
