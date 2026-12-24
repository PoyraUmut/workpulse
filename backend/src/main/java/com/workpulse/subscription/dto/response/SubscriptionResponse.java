package com.workpulse.subscription.dto.response;

import com.workpulse.subscription.enums.SubscriptionStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        String planCode,
        SubscriptionStatus status,
        LocalDateTime trialStartedAt,
        LocalDateTime trialEndsAt,
        LocalDateTime currentPeriodStart,
        LocalDateTime currentPeriodEnd,
        Boolean cancelAtPeriodEnd,
        LocalDateTime cancelledAt,
        long daysRemaining
) {
}
