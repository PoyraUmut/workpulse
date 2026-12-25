package com.workpulse.email.service;

import java.util.UUID;

public interface EmailOutboxService {

    UUID enqueue(String recipient, String subject, String body, String idempotencyKey);

    int dispatchBatch();
}
