package com.workpulse.email.repository;

import com.workpulse.email.entity.EmailOutboxMessage;
import com.workpulse.email.entity.EmailOutboxStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailOutboxRepository extends JpaRepository<EmailOutboxMessage, UUID> {

    Optional<EmailOutboxMessage> findByIdempotencyKey(String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<EmailOutboxMessage> findTop20ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            EmailOutboxStatus status,
            LocalDateTime now
    );

    @Modifying
    @Query("""
            update EmailOutboxMessage message
            set message.status = :pending, message.claimedAt = null,
                message.nextAttemptAt = :now
            where message.status = :processing and message.claimedAt < :cutoff
            """)
    int releaseStaleClaims(
            @Param("processing") EmailOutboxStatus processing,
            @Param("pending") EmailOutboxStatus pending,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now
    );
}
