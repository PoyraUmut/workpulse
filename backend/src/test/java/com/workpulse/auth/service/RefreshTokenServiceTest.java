package com.workpulse.auth.service;

import com.workpulse.auth.entity.RefreshToken;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.RefreshTokenRepository;
import com.workpulse.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private RefreshTokenRepository repository;
    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        repository = mock(RefreshTokenRepository.class);
        service = new RefreshTokenService(repository);
        ReflectionTestUtils.setField(service, "expirationDays", 7L);
    }

    @Test
    void rotateRevokesCurrentTokenAndPersistsReplacement() throws Exception {
        String rawToken = "existing-refresh-token";
        User user = mock(User.class);
        when(user.getEnabled()).thenReturn(true);
        RefreshToken current = new RefreshToken();
        current.setUser(user);
        current.setExpiresAt(LocalDateTime.now().plusDays(1));
        when(repository.findActiveByTokenHashForUpdate(hash(rawToken))).thenReturn(Optional.of(current));
        when(repository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.Rotation rotation = service.rotate(rawToken);
        String replacementHash = hash(rotation.refreshToken());

        assertNotNull(rotation.refreshToken());
        assertNotEquals(rawToken, rotation.refreshToken());
        assertEquals(user, rotation.user());
        assertNotNull(current.getRevokedAt());
        verify(repository).save(argThat(token ->
                token.getUser() == user
                        && token.getTokenHash().equals(replacementHash)
                        && token.getExpiresAt().isAfter(LocalDateTime.now())
        ));
    }

    @Test
    void rotateRejectsUnknownRefreshToken() throws Exception {
        String rawToken = "unknown-refresh-token";
        when(repository.findActiveByTokenHashForUpdate(hash(rawToken))).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.rotate(rawToken));

        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void rotateRejectsExpiredRefreshToken() throws Exception {
        String rawToken = "expired-refresh-token";
        RefreshToken current = new RefreshToken();
        current.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(repository.findActiveByTokenHashForUpdate(hash(rawToken))).thenReturn(Optional.of(current));

        assertThrows(BusinessException.class, () -> service.rotate(rawToken));

        assertNotNull(current.getRevokedAt());
        verify(repository, never()).save(any(RefreshToken.class));
    }

    @Test
    void rotateRejectsAndRevokesRefreshTokenWhenUserIsDisabled() throws Exception {
        String rawToken = "disabled-user-refresh-token";
        User user = mock(User.class);
        when(user.getEnabled()).thenReturn(false);
        RefreshToken current = new RefreshToken();
        current.setUser(user);
        current.setExpiresAt(LocalDateTime.now().plusDays(1));
        when(repository.findActiveByTokenHashForUpdate(hash(rawToken))).thenReturn(Optional.of(current));

        assertThrows(BusinessException.class, () -> service.rotate(rawToken));

        assertNotNull(current.getRevokedAt());
        verify(repository, never()).save(any(RefreshToken.class));
    }

    private String hash(String token) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))
        );
    }
}
