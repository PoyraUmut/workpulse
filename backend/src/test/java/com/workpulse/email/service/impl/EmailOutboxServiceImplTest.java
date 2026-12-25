package com.workpulse.email.service.impl;

import com.workpulse.email.entity.EmailOutboxMessage;
import com.workpulse.email.entity.EmailOutboxStatus;
import com.workpulse.email.repository.EmailOutboxRepository;
import com.workpulse.email.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class EmailOutboxServiceImplTest {

    @Test
    void enqueueReturnsExistingMessageForDuplicateIdempotencyKey() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID existingId = UUID.randomUUID();
        EmailOutboxMessage existing = mock(EmailOutboxMessage.class);
        when(existing.getId()).thenReturn(existingId);
        when(repository.findByIdempotencyKey("invitation:123")).thenReturn(Optional.of(existing));

        UUID result = service.enqueue(
                "person@example.test",
                "Invitation",
                "Activate your account",
                "invitation:123"
        );

        assertEquals(existingId, result);
        verify(repository, never()).save(any(EmailOutboxMessage.class));
    }

    @Test
    void enqueueReturnsExistingMessageWhenConcurrentInsertWinsUniqueConstraintRace() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID existingId = UUID.randomUUID();
        EmailOutboxMessage existing = mock(EmailOutboxMessage.class);
        when(existing.getId()).thenReturn(existingId);
        when(repository.findByIdempotencyKey("invitation:race"))
                .thenReturn(Optional.empty(), Optional.of(existing));
        when(repository.save(any(EmailOutboxMessage.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate idempotency key"));

        UUID result = service.enqueue(
                "person@example.test",
                "Invitation",
                "Activate your account",
                "invitation:race"
        );

        assertEquals(existingId, result);
        verify(repository).save(any(EmailOutboxMessage.class));
        verify(repository, times(2)).findByIdempotencyKey("invitation:race");
    }

    @Test
    void dispatchBatchMarksMessageAsSentAfterSuccessfulDelivery() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID id = UUID.randomUUID();
        EmailOutboxMessage message = pendingMessage(id, 0);
        prepareBatch(repository, message);
        when(repository.findById(id)).thenReturn(Optional.of(message));

        int processed = service.dispatchBatch();

        assertEquals(1, processed);
        verify(emailService).sendEmail(any());
        verify(message).setStatus(EmailOutboxStatus.SENT);
        verify(message).setClaimedAt(null);
        verify(message).setLastError(null);
    }

    @Test
    void dispatchBatchSchedulesRetryWithBackoffAfterDeliveryFailure() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID id = UUID.randomUUID();
        EmailOutboxMessage message = pendingMessage(id, 1);
        prepareBatch(repository, message);
        when(repository.findById(id)).thenReturn(Optional.of(message));
        doThrow(new IllegalStateException("SMTP unavailable"))
                .when(emailService).sendEmail(any());

        int processed = service.dispatchBatch();

        assertEquals(1, processed);
        verify(message).setStatus(EmailOutboxStatus.PENDING);
        verify(message).setAttemptCount(2);
        verify(message).setLastError("SMTP unavailable");
        verify(message).setClaimedAt(null);
        verify(message).setNextAttemptAt(argThat(value ->
                value != null && !value.isBefore(LocalDateTime.now().plusMinutes(3))
                        && !value.isAfter(LocalDateTime.now().plusMinutes(5))
        ));
    }

    @Test
    void dispatchBatchPermanentlyFailsMessageAfterMaximumAttempts() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID id = UUID.randomUUID();
        EmailOutboxMessage message = pendingMessage(id, 4);
        prepareBatch(repository, message);
        when(repository.findById(id)).thenReturn(Optional.of(message));
        doThrow(new IllegalStateException("SMTP rejected message"))
                .when(emailService).sendEmail(any());

        int processed = service.dispatchBatch();

        assertEquals(1, processed);
        verify(message).setStatus(EmailOutboxStatus.FAILED);
        verify(message).setAttemptCount(5);
        verify(message).setLastError("SMTP rejected message");
        verify(message).setClaimedAt(null);
        verify(message, never()).setNextAttemptAt(any());
    }

    @Test
    void dispatchBatchReleasesStaleClaimsBeforeClaimingPendingMessages() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mockTransactionTemplate();
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        when(repository.findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                eq(EmailOutboxStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        int processed = service.dispatchBatch();

        assertEquals(0, processed);
        verify(repository).releaseStaleClaims(
                eq(EmailOutboxStatus.PROCESSING),
                eq(EmailOutboxStatus.PENDING),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        );
        verifyNoInteractions(emailService);
    }

    private static TransactionTemplate mockTransactionTemplate() {
        TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });
        doAnswer(invocation -> {
            Consumer<TransactionStatus> callback = invocation.getArgument(0);
            callback.accept(mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        return transactionTemplate;
    }

    private static EmailOutboxMessage pendingMessage(UUID id, int attempts) {
        EmailOutboxMessage message = mock(EmailOutboxMessage.class);
        when(message.getId()).thenReturn(id);
        when(message.getRecipient()).thenReturn("person@example.test");
        when(message.getSubject()).thenReturn("Invitation");
        when(message.getBody()).thenReturn("Activate your account");
        when(message.getAttemptCount()).thenReturn(attempts);
        return message;
    }

    private static void prepareBatch(EmailOutboxRepository repository, EmailOutboxMessage message) {
        when(repository.findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                eq(EmailOutboxStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(message));
        when(repository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
    }
}
