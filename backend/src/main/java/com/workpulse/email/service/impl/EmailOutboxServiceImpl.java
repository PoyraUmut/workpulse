package com.workpulse.email.service.impl;

import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.entity.EmailOutboxMessage;
import com.workpulse.email.entity.EmailOutboxStatus;
import com.workpulse.email.repository.EmailOutboxRepository;
import com.workpulse.email.service.EmailOutboxService;
import com.workpulse.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailOutboxServiceImpl implements EmailOutboxService {

    private static final int MAX_ATTEMPTS = 5;
    private final EmailOutboxRepository outboxRepository;
    private final EmailService emailService;
    private final TransactionTemplate transactionTemplate;

    @Override
    public UUID enqueue(String recipient, String subject, String body, String idempotencyKey) {
        try {
            return transactionTemplate.execute(status ->
                    outboxRepository.findByIdempotencyKey(idempotencyKey)
                            .map(EmailOutboxMessage::getId)
                            .orElseGet(() -> {
                                EmailOutboxMessage message = new EmailOutboxMessage();
                                message.setRecipient(recipient);
                                message.setSubject(subject);
                                message.setBody(body);
                                message.setIdempotencyKey(idempotencyKey);
                                message.setStatus(EmailOutboxStatus.PENDING);
                                message.setAttemptCount(0);
                                message.setNextAttemptAt(LocalDateTime.now());
                                return outboxRepository.save(message).getId();
                            })
            );
        } catch (DataIntegrityViolationException exception) {
            return outboxRepository.findByIdempotencyKey(idempotencyKey)
                    .map(EmailOutboxMessage::getId)
                    .orElseThrow(() -> exception);
        }
    }

    @Override
    public int dispatchBatch() {
        List<EmailOutboxMessage> messages = transactionTemplate.execute(status -> claimBatch());
        if (messages == null || messages.isEmpty()) {
            return 0;
        }
        for (EmailOutboxMessage message : messages) {
            try {
                emailService.sendEmail(new EmailRequest(
                        message.getRecipient(),
                        message.getSubject(),
                        message.getBody()
                ));
                markSent(message.getId());
            } catch (Exception exception) {
                markFailed(message.getId(), exception);
            }
        }
        return messages.size();
    }

    private List<EmailOutboxMessage> claimBatch() {
        LocalDateTime now = LocalDateTime.now();
        outboxRepository.releaseStaleClaims(
                EmailOutboxStatus.PROCESSING,
                EmailOutboxStatus.PENDING,
                now.minusMinutes(10),
                now
        );
        List<EmailOutboxMessage> messages =
                outboxRepository.findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        EmailOutboxStatus.PENDING,
                        now
                );
        messages.forEach(message -> {
            message.setStatus(EmailOutboxStatus.PROCESSING);
            message.setClaimedAt(now);
        });
        return outboxRepository.saveAll(messages);
    }

    private void markSent(UUID id) {
        transactionTemplate.executeWithoutResult(status -> outboxRepository.findById(id).ifPresent(message -> {
            message.setStatus(EmailOutboxStatus.SENT);
            message.setClaimedAt(null);
            message.setLastError(null);
        }));
    }

    private void markFailed(UUID id, Exception exception) {
        transactionTemplate.executeWithoutResult(status -> outboxRepository.findById(id).ifPresent(message -> {
            int attempts = message.getAttemptCount() + 1;
            message.setAttemptCount(attempts);
            message.setClaimedAt(null);
            message.setLastError(errorMessage(exception));
            if (attempts >= MAX_ATTEMPTS) {
                message.setStatus(EmailOutboxStatus.FAILED);
            } else {
                message.setStatus(EmailOutboxStatus.PENDING);
                message.setNextAttemptAt(LocalDateTime.now().plusMinutes(Math.min(60, 1L << attempts)));
            }
        }));
    }

    private String errorMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return exception.getClass().getSimpleName();
        }
        return message.length() > 1000 ? message.substring(0, 1000) : message;
    }
}
