package com.workpulse.email.service.impl;

import com.workpulse.email.entity.EmailOutboxMessage;
import com.workpulse.email.repository.EmailOutboxRepository;
import com.workpulse.email.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailOutboxServiceImplTest {

    @Test
    void enqueueReturnsExistingMessageForDuplicateIdempotencyKey() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailService emailService = mock(EmailService.class);
        TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
        EmailOutboxServiceImpl service = new EmailOutboxServiceImpl(
                repository,
                emailService,
                transactionTemplate
        );
        UUID existingId = UUID.randomUUID();
        EmailOutboxMessage existing = mock(EmailOutboxMessage.class);
        when(existing.getId()).thenReturn(existingId);
        when(repository.findByIdempotencyKey("invitation:123")).thenReturn(Optional.of(existing));
        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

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
        TransactionTemplate transactionTemplate = mock(TransactionTemplate.class);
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
        when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(mock(TransactionStatus.class));
        });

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

}
