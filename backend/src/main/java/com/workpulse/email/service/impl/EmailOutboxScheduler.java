package com.workpulse.email.service.impl;

import com.workpulse.email.service.EmailOutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class EmailOutboxScheduler {

    private final EmailOutboxService emailOutboxService;

    @Scheduled(fixedDelayString = "${app.email.outbox.poll-interval-ms:5000}")
    public void dispatchPendingEmails() {
        int processed = emailOutboxService.dispatchBatch();
        if (processed > 0) {
            log.info("Processed {} email outbox messages.", processed);
        }
    }
}
