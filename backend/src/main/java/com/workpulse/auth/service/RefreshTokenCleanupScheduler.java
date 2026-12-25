package com.workpulse.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenCleanupScheduler {

    private final RefreshTokenService refreshTokenService;

    @Scheduled(cron = "${app.auth.refresh-token-cleanup-cron:0 30 3 * * *}")
    public void cleanupExpiredTokens() {
        int deleted = refreshTokenService.cleanupExpiredTokens();
        if (deleted > 0) {
            log.info("Removed {} expired or old revoked refresh tokens.", deleted);
        }
    }
}
