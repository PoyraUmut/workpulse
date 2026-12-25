package com.workpulse.auth.service;

import com.workpulse.auth.entity.RefreshToken;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.RefreshTokenRepository;
import com.workpulse.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 64;

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.auth.refresh-token-expiration-days:7}")
    private long expirationDays;

    @Transactional
    public String issue(User user) {
        String rawToken = generateToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(rawToken));
        refreshToken.setExpiresAt(LocalDateTime.now().plusDays(expirationDays));
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public Rotation rotate(String rawToken) {
        RefreshToken current = refreshTokenRepository.findActiveByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new BusinessException("Refresh token is invalid or expired."));
        if (!current.getExpiresAt().isAfter(LocalDateTime.now())) {
            current.setRevokedAt(LocalDateTime.now());
            throw new BusinessException("Refresh token is invalid or expired.");
        }

        User user = current.getUser();
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            current.setRevokedAt(LocalDateTime.now());
            throw new BusinessException("Refresh token is invalid or expired.");
        }
        current.setRevokedAt(LocalDateTime.now());
        String replacement = issue(user);
        return new Rotation(user, replacement);
    }

    @Transactional
    public void revokeAll(User user) {
        refreshTokenRepository.revokeAllByUserId(user.getId(), LocalDateTime.now());
    }

    @Transactional
    public int cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        return refreshTokenRepository.deleteExpiredOrOldRevoked(now, now.minusDays(30));
    }

    private String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    public record Rotation(User user, String refreshToken) {
    }
}
