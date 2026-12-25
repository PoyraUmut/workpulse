package com.workpulse.subscription.service.impl;

import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.subscription.dto.response.SubscriptionResponse;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.subscription.enums.SubscriptionStatus;
import com.workpulse.subscription.repository.SubscriptionRepository;
import com.workpulse.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionServiceImpl implements SubscriptionService {

    private static final int TRIAL_DAYS = 30;

    private final SubscriptionRepository subscriptionRepository;
    private final TenantService tenantService;

    @Override
    public Subscription initializeTrial(Organization organization) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Subscription subscription = new Subscription();
        subscription.setOrganization(organization);
        subscription.setPlanCode("TRIAL");
        subscription.setStatus(SubscriptionStatus.TRIALING);
        subscription.setTrialStartedAt(now);
        subscription.setTrialEndsAt(now.plusDays(TRIAL_DAYS));
        subscription.setCurrentPeriodStart(now);
        subscription.setCurrentPeriodEnd(now.plusDays(TRIAL_DAYS));
        subscription.setCancelAtPeriodEnd(false);
        return subscriptionRepository.save(subscription);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionResponse getCurrent() {
        Subscription subscription = findCurrent();
        synchronizeStatus(subscription);
        return toResponse(subscription);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionResponse scheduleCancellation() {
        Subscription subscription = findCurrent();
        synchronizeStatus(subscription);
        if (subscription.getStatus() == SubscriptionStatus.EXPIRED
                || subscription.getStatus() == SubscriptionStatus.CANCELLED
                || subscription.getStatus() == SubscriptionStatus.PAST_DUE) {
            return toResponse(subscription);
        }
        subscription.setCancelAtPeriodEnd(true);
        return toResponse(subscriptionRepository.save(subscription));
    }

    private Subscription findCurrent() {
        return subscriptionRepository.findByOrganization_Id(tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found."));
    }

    private void synchronizeStatus(Subscription subscription) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (subscription.getStatus() == SubscriptionStatus.TRIALING
                && !now.isBefore(subscription.getTrialEndsAt())) {
            if (Boolean.TRUE.equals(subscription.getCancelAtPeriodEnd())) {
                subscription.setStatus(SubscriptionStatus.CANCELLED);
                subscription.setCancelledAt(now);
            } else {
                subscription.setStatus(SubscriptionStatus.EXPIRED);
            }
            subscriptionRepository.save(subscription);
        } else if (subscription.getStatus() == SubscriptionStatus.ACTIVE
                && !now.isBefore(subscription.getCurrentPeriodEnd())) {
            if (Boolean.TRUE.equals(subscription.getCancelAtPeriodEnd())) {
                subscription.setStatus(SubscriptionStatus.CANCELLED);
                subscription.setCancelledAt(now);
            } else if (!now.isBefore(subscription.getCurrentPeriodEnd().plusDays(7))) {
                subscription.setStatus(SubscriptionStatus.EXPIRED);
            } else {
                subscription.setStatus(SubscriptionStatus.PAST_DUE);
            }
            subscriptionRepository.save(subscription);
        } else if (subscription.getStatus() == SubscriptionStatus.PAST_DUE
                && !now.isBefore(subscription.getCurrentPeriodEnd().plusDays(7))) {
            subscription.setStatus(SubscriptionStatus.EXPIRED);
            subscriptionRepository.save(subscription);
        }
    }

    private SubscriptionResponse toResponse(Subscription subscription) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        long daysRemaining = subscription.getStatus() == SubscriptionStatus.TRIALING
                ? Math.max(0, (Duration.between(now, subscription.getTrialEndsAt()).getSeconds() + 86399) / 86400)
                : 0;
        return new SubscriptionResponse(
                subscription.getId(),
                subscription.getPlanCode(),
                subscription.getStatus(),
                subscription.getTrialStartedAt(),
                subscription.getTrialEndsAt(),
                subscription.getCurrentPeriodStart(),
                subscription.getCurrentPeriodEnd(),
                subscription.getCancelAtPeriodEnd(),
                subscription.getCancelledAt(),
                daysRemaining
        );
    }
}
