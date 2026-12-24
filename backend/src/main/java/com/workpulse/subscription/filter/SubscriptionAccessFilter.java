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
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Component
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

        if (tenant == null || requestUri.startsWith("/api/v1/subscriptions/")) {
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
        if (subscription.getStatus() == SubscriptionStatus.TRIALING
                && !LocalDateTime.now(ZoneOffset.UTC).isBefore(subscription.getTrialEndsAt())) {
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
