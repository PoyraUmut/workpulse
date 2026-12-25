package com.workpulse.subscription.dto.response;

import com.workpulse.subscription.enums.BillingPeriod;
import com.workpulse.subscription.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record SubscriptionPaymentResponse(
        UUID id,
        String organizationName,
        BillingPeriod billingPeriod,
        String planCode,
        BigDecimal amount,
        String currency,
        String transferReference,
        String note,
        PaymentStatus status,
        BigDecimal verifiedAmount,
        String reviewNote,
        LocalDateTime reviewedAt,
        LocalDateTime createdAt,
        LocalDateTime periodStart,
        LocalDateTime periodEnd,
        Integer employeeCountSnapshot,
        LocalDateTime employeeCountCapturedAt
) {
}
