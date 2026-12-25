package com.workpulse.subscription.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.repository.EmployeeEmploymentPeriodRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.subscription.dto.request.ReviewSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.request.SubmitSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.response.SubscriptionPaymentResponse;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.subscription.entity.SubscriptionPayment;
import com.workpulse.subscription.enums.BillingPeriod;
import com.workpulse.subscription.enums.PaymentStatus;
import com.workpulse.subscription.enums.SubscriptionStatus;
import com.workpulse.subscription.repository.SubscriptionPaymentRepository;
import com.workpulse.subscription.repository.SubscriptionRepository;
import com.workpulse.subscription.service.SubscriptionPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionPaymentServiceImpl implements SubscriptionPaymentService {

    private final SubscriptionPaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final OrganizationRepository organizationRepository;
    private final TenantService tenantService;
    private final EmployeeEmploymentPeriodRepository employmentPeriodRepository;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionPaymentResponse submit(SubmitSubscriptionPaymentRequest request) {
        UUID organizationId = tenantService.getOrganizationId();
        if (paymentRepository.existsByOrganization_IdAndStatus(organizationId, PaymentStatus.PENDING)) {
            throw new BusinessException("İncelenmekte olan bir ödeme bildiriminiz zaten bulunuyor.");
        }

        Organization organization = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization not found."));
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setOrganization(organization);
        payment.setPlanCode(request.planCode().trim().toUpperCase(Locale.ROOT));
        payment.setBillingPeriod(request.billingPeriod());
        payment.setAmount(request.amount());
        payment.setCurrency(organization.getCurrency());
        payment.setTransferReference(request.transferReference().trim());
        payment.setNote(request.note() == null ? null : request.note().trim());
        payment.setStatus(PaymentStatus.PENDING);
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionPaymentResponse> findMine() {
        return paymentRepository.findAllByOrganization_IdOrderByCreatedAtDesc(tenantService.getOrganizationId())
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<SubscriptionPaymentResponse> findPending() {
        return paymentRepository.findAllByStatusOrderByCreatedAtAsc(PaymentStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SubscriptionPaymentResponse approve(UUID paymentId, ReviewSubscriptionPaymentRequest request) {
        SubscriptionPayment payment = findPendingPayment(paymentId);
        if (request.verifiedAmount().compareTo(payment.getAmount()) != 0) {
            throw new BusinessException("Doğrulanan tutar bildirilen tutarla eşleşmiyor. Ödemeyi reddedip yeniden bildirim isteyin.");
        }
        Subscription subscription = subscriptionRepository.findByOrganization_Id(payment.getOrganization().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Subscription not found."));
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime periodStart = subscription.getStatus() == SubscriptionStatus.ACTIVE
                && subscription.getCurrentPeriodEnd().isAfter(now)
                ? subscription.getCurrentPeriodEnd() : now;
        LocalDateTime periodEnd = payment.getBillingPeriod() == BillingPeriod.MONTHLY
                ? periodStart.plusMonths(1) : periodStart.plusYears(1);

        payment.setStatus(PaymentStatus.APPROVED);
        payment.setVerifiedAmount(request.verifiedAmount());
        payment.setReviewNote(request.reviewNote());
        payment.setReviewedBy(tenantService.getUserId());
        payment.setReviewedAt(now);
        payment.setPeriodStart(periodStart);
        payment.setPeriodEnd(periodEnd);
        if (!periodStart.isAfter(now)) {
            captureEmployeeCount(payment, now);
        }

        subscription.setPlanCode(payment.getPlanCode());
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setCurrentPeriodStart(periodStart);
        subscription.setCurrentPeriodEnd(periodEnd);
        subscription.setCancelAtPeriodEnd(false);
        subscription.setCancelledAt(null);

        subscriptionRepository.save(subscription);
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SubscriptionPaymentResponse reject(UUID paymentId, String reviewNote) {
        SubscriptionPayment payment = findPendingPayment(paymentId);
        payment.setStatus(PaymentStatus.REJECTED);
        payment.setReviewNote(reviewNote);
        payment.setReviewedBy(tenantService.getUserId());
        payment.setReviewedAt(LocalDateTime.now(ZoneOffset.UTC));
        return toResponse(paymentRepository.save(payment));
    }

    @Override
    public int captureDueEmployeeCounts() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        List<SubscriptionPayment> duePayments = paymentRepository.findDueForEmployeeCountSnapshot(
                PaymentStatus.APPROVED, now
        );
        for (SubscriptionPayment payment : duePayments) {
            captureEmployeeCount(payment, now);
            paymentRepository.save(payment);
        }
        return duePayments.size();
    }

    private void captureEmployeeCount(SubscriptionPayment payment, LocalDateTime capturedAt) {
        LocalDate periodStartDate = payment.getPeriodStart()
                .atZone(ZoneOffset.UTC)
                .withZoneSameInstant(ZoneId.of(payment.getOrganization().getTimezone()))
                .toLocalDate();
        long employeeCount = employmentPeriodRepository.countEmployeesEmployedOnDate(
                payment.getOrganization().getId(),
                periodStartDate
        );
        payment.setEmployeeCountSnapshot(Math.toIntExact(employeeCount));
        payment.setEmployeeCountCapturedAt(capturedAt);
    }

    private SubscriptionPayment findPendingPayment(UUID paymentId) {
        SubscriptionPayment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("Bu ödeme bildirimi daha önce değerlendirilmiş.");
        }
        return payment;
    }

    private SubscriptionPaymentResponse toResponse(SubscriptionPayment payment) {
        return new SubscriptionPaymentResponse(
                payment.getId(),
                payment.getOrganization().getName(),
                payment.getBillingPeriod(),
                payment.getPlanCode(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getTransferReference(),
                payment.getNote(),
                payment.getStatus(),
                payment.getVerifiedAmount(),
                payment.getReviewNote(),
                payment.getReviewedAt(),
                payment.getCreatedAt(),
                payment.getPeriodStart(),
                payment.getPeriodEnd(),
                payment.getEmployeeCountSnapshot(),
                payment.getEmployeeCountCapturedAt()
        );
    }
}
