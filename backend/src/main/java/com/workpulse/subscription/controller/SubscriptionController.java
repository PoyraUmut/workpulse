package com.workpulse.subscription.controller;

import com.workpulse.subscription.dto.response.SubscriptionResponse;
import com.workpulse.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping("/me")
    public SubscriptionResponse getCurrent() {
        return subscriptionService.getCurrent();
    }

    @PostMapping("/cancellation")
    public SubscriptionResponse scheduleCancellation() {
        return subscriptionService.scheduleCancellation();
    }
}
