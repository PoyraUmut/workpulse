package com.workpulse.subscription.filter;

import com.workpulse.common.security.TenantContext;
import com.workpulse.subscription.entity.Subscription;
import com.workpulse.subscription.enums.SubscriptionStatus;
import com.workpulse.subscription.repository.SubscriptionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@RequiredArgsConstructor
public class SubscriptionAccessFilter extends OncePerRequestFilter {

    private final SubscriptionRepository subscriptionRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        var tenant = TenantContext.getCurrentUser();
        String requestUri = request.getRequestURI();

        if (tenant == null || requestUri.startsWith("/api/v1/subscriptions/")
                || requestUri.equals("/api/v1/exports/organization")
                || requestUri.equals("/api/v1/auth/mfa/setup")
                || requestUri.equals("/api/v1/auth/mfa/confirm")) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<Subscription> optionalSubscription =
                subscriptionRepository.findByOrganization_Id(tenant.organizationId());

        if (optionalSubscription.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        Subscription subscription = optionalSubscription.get();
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

        if (subscription.getStatus() == SubscriptionStatus.EXPIRED
                || subscription.getStatus() == SubscriptionStatus.CANCELLED) {
            response.setStatus(HttpServletResponse.SC_PAYMENT_REQUIRED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"message\":\"Abonelik süreniz sona erdi. Devam etmek için aboneliğinizi yönetin.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
