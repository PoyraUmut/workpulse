package com.workpulse.subscription.service.impl;

import com.workpulse.subscription.service.SubscriptionPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SubscriptionBillingSnapshotScheduler {

    private final SubscriptionPaymentService subscriptionPaymentService;

    @Scheduled(fixedDelayString = "${app.subscription.billing-snapshot.poll-interval-ms:60000}")
    public void captureDueEmployeeCounts() {
        int captured = subscriptionPaymentService.captureDueEmployeeCounts();
        if (captured > 0) {
            log.info("Captured employee counts for {} subscription billing periods.", captured);
        }
    }
}
