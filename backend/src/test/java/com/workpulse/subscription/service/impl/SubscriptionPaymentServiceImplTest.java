package com.workpulse.subscription.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.repository.EmployeeEmploymentPeriodRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.subscription.dto.request.ReviewSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.request.SubmitSubscriptionPaymentRequest;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.subscription.entity.SubscriptionPayment;
import com.workpulse.subscription.enums.BillingPeriod;
import com.workpulse.subscription.enums.PaymentStatus;
import com.workpulse.subscription.enums.SubscriptionStatus;
import com.workpulse.subscription.repository.SubscriptionPaymentRepository;
import com.workpulse.subscription.repository.SubscriptionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubscriptionPaymentServiceImplTest {

    @Mock
    private SubscriptionPaymentRepository paymentRepository;

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private EmployeeEmploymentPeriodRepository employmentPeriodRepository;

    @InjectMocks
    private SubscriptionPaymentServiceImpl paymentService;

    @Test
    void submit_shouldCreatePendingPaymentForCurrentOrganization() {
        UUID organizationId = UUID.randomUUID();
        Organization organization = new Organization();
        organization.setName("WorkPulse Test");
        organization.setCurrency("TRY");
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(paymentRepository.existsByOrganization_IdAndStatus(organizationId, PaymentStatus.PENDING))
                .thenReturn(false);
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(paymentRepository.save(any(SubscriptionPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = paymentService.submit(new SubmitSubscriptionPaymentRequest(
                "starter", BillingPeriod.MONTHLY, new BigDecimal("1250.00"), "BANK-REF-01", "Monthly payment"
        ));

        assertEquals(PaymentStatus.PENDING, response.status());
        assertEquals("STARTER", response.planCode());
        assertEquals("TRY", response.currency());
        assertEquals(new BigDecimal("1250.00"), response.amount());
    }

    @Test
    void submit_shouldRejectSecondPendingPayment() {
        UUID organizationId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(paymentRepository.existsByOrganization_IdAndStatus(organizationId, PaymentStatus.PENDING))
                .thenReturn(true);

        assertThrows(BusinessException.class, () -> paymentService.submit(new SubmitSubscriptionPaymentRequest(
                "STARTER", BillingPeriod.MONTHLY, new BigDecimal("1250.00"), "BANK-REF-02", null
        )));
        verify(paymentRepository, never()).save(any(SubscriptionPayment.class));
    }

    @Test
    void approve_shouldActivateSubscriptionOnlyAfterPlatformReview() {
        UUID paymentId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        Organization organization = mock(Organization.class);
        when(organization.getName()).thenReturn("WorkPulse Test");
        when(organization.getId()).thenReturn(organizationId);
        when(organization.getTimezone()).thenReturn("Europe/Istanbul");
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setOrganization(organization);
        payment.setPlanCode("STARTER");
        payment.setBillingPeriod(BillingPeriod.YEARLY);
        payment.setAmount(new BigDecimal("10000.00"));
        payment.setCurrency("TRY");
        payment.setTransferReference("BANK-REF-03");
        payment.setStatus(PaymentStatus.PENDING);
        Subscription subscription = new Subscription();
        subscription.setOrganization(organization);
        subscription.setPlanCode("TRIAL");
        subscription.setStatus(SubscriptionStatus.EXPIRED);
        subscription.setTrialStartedAt(LocalDateTime.now().minusDays(30));
        subscription.setTrialEndsAt(LocalDateTime.now());
        subscription.setCurrentPeriodStart(LocalDateTime.now().minusDays(30));
        subscription.setCurrentPeriodEnd(LocalDateTime.now());
        when(paymentRepository.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
        when(subscriptionRepository.findByOrganization_Id(any())).thenReturn(Optional.of(subscription));
        when(tenantService.getUserId()).thenReturn(reviewerId);
        when(employmentPeriodRepository.countEmployeesEmployedOnDate(any(), any())).thenReturn(12L);
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        var response = paymentService.approve(paymentId,
                new ReviewSubscriptionPaymentRequest(new BigDecimal("10000.00"), "Transfer verified"));

        assertEquals(PaymentStatus.APPROVED, response.status());
        assertEquals(Integer.valueOf(12), response.employeeCountSnapshot());
        assertEquals(SubscriptionStatus.ACTIVE, subscription.getStatus());
        assertEquals("STARTER", subscription.getPlanCode());
        assertEquals(reviewerId, payment.getReviewedBy());
        assertEquals(Integer.valueOf(12), payment.getEmployeeCountSnapshot());
        assertEquals(payment.getPeriodStart(), subscription.getCurrentPeriodStart());
        assertEquals(1, java.time.Duration.between(
                subscription.getCurrentPeriodStart(), subscription.getCurrentPeriodEnd()
        ).toDays() / 365);
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void captureDueEmployeeCounts_shouldSnapshotEmployeesEmployedOnTheBillingStartDate() {
        UUID organizationId = UUID.randomUUID();
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(organizationId);
        when(organization.getTimezone()).thenReturn("Europe/Istanbul");
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setOrganization(organization);
        payment.setStatus(PaymentStatus.APPROVED);
        LocalDateTime periodStart = LocalDateTime.now(ZoneOffset.UTC).minusDays(2);
        payment.setPeriodStart(periodStart);
        LocalDate periodStartDate = periodStart.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of("Europe/Istanbul"))
                .toLocalDate();

        when(paymentRepository.findDueForEmployeeCountSnapshot(eq(PaymentStatus.APPROVED), any()))
                .thenReturn(List.of(payment));
        when(employmentPeriodRepository.countEmployeesEmployedOnDate(organizationId, periodStartDate))
                .thenReturn(7L);
        when(paymentRepository.save(payment)).thenReturn(payment);

        int captured = paymentService.captureDueEmployeeCounts();

        assertEquals(1, captured);
        assertEquals(Integer.valueOf(7), payment.getEmployeeCountSnapshot());
        org.junit.jupiter.api.Assertions.assertNotNull(payment.getEmployeeCountCapturedAt());
        verify(paymentRepository).save(payment);
    }

    @Test
    void reject_shouldNotActivateSubscription() {
        UUID paymentId = UUID.randomUUID();
        Organization organization = new Organization();
        organization.setName("WorkPulse Test");
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setOrganization(organization);
        payment.setStatus(PaymentStatus.PENDING);
        when(paymentRepository.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
        when(tenantService.getUserId()).thenReturn(UUID.randomUUID());
        when(paymentRepository.save(payment)).thenReturn(payment);

        var response = paymentService.reject(paymentId, "Reference could not be verified");

        assertEquals(PaymentStatus.REJECTED, response.status());
        verify(subscriptionRepository, never()).save(any(Subscription.class));
    }

    @Test
    void approve_shouldRejectAlreadyReviewedPayment() {
        UUID paymentId = UUID.randomUUID();
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setStatus(PaymentStatus.REJECTED);
        when(paymentRepository.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(BusinessException.class, () -> paymentService.approve(paymentId,
                new ReviewSubscriptionPaymentRequest(new BigDecimal("1000.00"), null)));
    }

    @Test
    void approve_shouldRejectWhenVerifiedAmountDoesNotMatchReportedAmount() {
        UUID paymentId = UUID.randomUUID();
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmount(new BigDecimal("1250.00"));
        when(paymentRepository.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));

        assertThrows(BusinessException.class, () -> paymentService.approve(paymentId,
                new ReviewSubscriptionPaymentRequest(new BigDecimal("1200.00"), "Partial transfer")));
        verify(subscriptionRepository, never()).save(any(Subscription.class));
    }


    @Test
    void approve_shouldStartRenewalAfterCurrentPaidPeriod() {
        UUID paymentId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        Organization organization = new Organization();
        organization.setName("WorkPulse Test");
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setOrganization(organization);
        payment.setPlanCode("STARTER");
        payment.setBillingPeriod(BillingPeriod.MONTHLY);
        payment.setAmount(new BigDecimal("1250.00"));
        payment.setStatus(PaymentStatus.PENDING);
        Subscription subscription = new Subscription();
        LocalDateTime now = LocalDateTime.now(java.time.ZoneOffset.UTC);
        LocalDateTime currentPeriodEnd = now.plusDays(10);
        subscription.setOrganization(organization);
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(now.minusDays(20));
        subscription.setCurrentPeriodEnd(currentPeriodEnd);
        when(paymentRepository.findByIdForUpdate(paymentId)).thenReturn(Optional.of(payment));
        when(subscriptionRepository.findByOrganization_Id(any())).thenReturn(Optional.of(subscription));
        when(tenantService.getUserId()).thenReturn(reviewerId);
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(subscriptionRepository.save(subscription)).thenReturn(subscription);

        paymentService.approve(paymentId,
                new ReviewSubscriptionPaymentRequest(new BigDecimal("1250.00"), null));

        assertEquals(currentPeriodEnd, subscription.getCurrentPeriodStart());
        assertEquals(currentPeriodEnd.plusMonths(1), subscription.getCurrentPeriodEnd());
    }

}
