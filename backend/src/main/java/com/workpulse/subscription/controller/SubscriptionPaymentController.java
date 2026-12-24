package com.workpulse.subscription.controller;

import com.workpulse.subscription.dto.request.ReviewSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.request.SubmitSubscriptionPaymentRequest;
import com.workpulse.subscription.dto.response.SubscriptionPaymentResponse;
import com.workpulse.subscription.service.SubscriptionPaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscriptions/payments")
@RequiredArgsConstructor
public class SubscriptionPaymentController {

    private final SubscriptionPaymentService paymentService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SubscriptionPaymentResponse submit(@Valid @RequestBody SubmitSubscriptionPaymentRequest request) {
        return paymentService.submit(request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SubscriptionPaymentResponse> findMine() {
        return paymentService.findMine();
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public List<SubscriptionPaymentResponse> findPending() {
        return paymentService.findPending();
    }

    @PostMapping("/{paymentId}/approve")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SubscriptionPaymentResponse approve(
            @PathVariable UUID paymentId,
            @Valid @RequestBody ReviewSubscriptionPaymentRequest request
    ) {
        return paymentService.approve(paymentId, request);
    }

    @PostMapping("/{paymentId}/reject")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SubscriptionPaymentResponse reject(
            @PathVariable UUID paymentId,
            @RequestBody(required = false) String reviewNote
    ) {
        return paymentService.reject(paymentId, reviewNote);
    }
}
