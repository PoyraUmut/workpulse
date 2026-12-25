package com.workpulse.subscription.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.subscription.enums.SubscriptionStatus;
import com.workpulse.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceImplTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private TenantService tenantService;

    @InjectMocks
    private SubscriptionServiceImpl subscriptionService;

    @Test
    void initializeTrial_shouldCreateThirtyDayTrial() {
        Organization organization = new Organization();
        when(subscriptionRepository.save(any(Subscription.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Subscription subscription = subscriptionService.initializeTrial(organization);

        assertEquals("TRIAL", subscription.getPlanCode());
        assertEquals(SubscriptionStatus.TRIALING, subscription.getStatus());
        assertEquals(30, java.time.Duration.between(
                subscription.getTrialStartedAt(), subscription.getTrialEndsAt()
        ).toDays());
        assertEquals(organization, subscription.getOrganization());
    }

    @Test
    void getCurrent_shouldExpireTrialWhenEndDateHasPassed() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("TRIAL");
        subscription.setStatus(SubscriptionStatus.TRIALING);
        subscription.setTrialStartedAt(now.minusDays(31));
        subscription.setTrialEndsAt(now.minusDays(1));
        subscription.setCurrentPeriodStart(now.minusDays(31));
        subscription.setCurrentPeriodEnd(now.minusDays(1));
        subscription.setCancelAtPeriodEnd(false);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.getCurrent();

        assertEquals(SubscriptionStatus.EXPIRED, response.status());
        assertEquals(0, response.daysRemaining());
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void scheduleCancellation_shouldMarkCurrentSubscriptionForPeriodEnd() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("TRIAL");
        subscription.setStatus(SubscriptionStatus.TRIALING);
        subscription.setTrialStartedAt(now.minusDays(2));
        subscription.setTrialEndsAt(now.plusDays(28));
        subscription.setCurrentPeriodStart(now.minusDays(2));
        subscription.setCurrentPeriodEnd(now.plusDays(28));
        subscription.setCancelAtPeriodEnd(false);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.scheduleCancellation();

        assertEquals(true, response.cancelAtPeriodEnd());
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void getCurrent_shouldMoveExpiredPaidPeriodIntoGracePeriod() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("STARTER");
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setTrialStartedAt(now.minusDays(60));
        subscription.setTrialEndsAt(now.minusDays(30));
        subscription.setCurrentPeriodStart(now.minusMonths(1));
        subscription.setCurrentPeriodEnd(now.minusHours(1));
        subscription.setCancelAtPeriodEnd(false);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.getCurrent();

        assertEquals(SubscriptionStatus.PAST_DUE, response.status());
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void getCurrent_shouldExpirePaidSubscriptionAfterSevenDayGracePeriod() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("STARTER");
        subscription.setStatus(SubscriptionStatus.PAST_DUE);
        subscription.setTrialStartedAt(now.minusDays(60));
        subscription.setTrialEndsAt(now.minusDays(30));
        subscription.setCurrentPeriodStart(now.minusMonths(2));
        subscription.setCurrentPeriodEnd(now.minusDays(8));
        subscription.setCancelAtPeriodEnd(false);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.getCurrent();

        assertEquals(SubscriptionStatus.EXPIRED, response.status());
        verify(subscriptionRepository).save(subscription);
    }


    @Test
    void getCurrent_shouldFinalizeScheduledTrialCancellation() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("TRIAL");
        subscription.setStatus(SubscriptionStatus.TRIALING);
        subscription.setTrialStartedAt(now.minusDays(31));
        subscription.setTrialEndsAt(now.minusDays(1));
        subscription.setCurrentPeriodStart(now.minusDays(31));
        subscription.setCurrentPeriodEnd(now.minusDays(1));
        subscription.setCancelAtPeriodEnd(true);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.getCurrent();

        assertEquals(SubscriptionStatus.CANCELLED, response.status());
        verify(subscriptionRepository).save(subscription);
    }


    @Test
    void getCurrent_shouldExpirePaidSubscriptionWhenFirstAccessIsAfterGracePeriod() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        subscription.setPlanCode("STARTER");
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setTrialStartedAt(now.minusDays(60));
        subscription.setTrialEndsAt(now.minusDays(30));
        subscription.setCurrentPeriodStart(now.minusDays(40));
        subscription.setCurrentPeriodEnd(now.minusDays(8));
        subscription.setCancelAtPeriodEnd(false);
        when(subscriptionRepository.findByOrganization_Id(organizationId))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = subscriptionService.getCurrent();

        assertEquals(SubscriptionStatus.EXPIRED, response.status());
        verify(subscriptionRepository).save(subscription);
    }

}
