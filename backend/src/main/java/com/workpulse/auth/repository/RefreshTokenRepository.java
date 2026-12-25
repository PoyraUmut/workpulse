package com.workpulse.auth.repository;

import com.workpulse.auth.entity.RefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select token from RefreshToken token
            join fetch token.user user
            join fetch user.organization
            where token.tokenHash = :tokenHash
              and token.revokedAt is null
            """)
    Optional<RefreshToken> findActiveByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            update RefreshToken token
            set token.revokedAt = :revokedAt
            where token.user.id = :userId and token.revokedAt is null
            """)
    int revokeAllByUserId(
            @Param("userId") UUID userId,
            @Param("revokedAt") LocalDateTime revokedAt
    );

    @Modifying
    @Query("""
            delete from RefreshToken token
            where token.expiresAt < :expiredBefore
               or (token.revokedAt is not null and token.revokedAt < :revokedBefore)
            """)
    int deleteExpiredOrOldRevoked(
            @Param("expiredBefore") LocalDateTime expiredBefore,
            @Param("revokedBefore") LocalDateTime revokedBefore
    );
}
