package com.workpulse.auth.controller;

import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.dto.request.MfaLoginRequest;
import com.workpulse.auth.dto.response.LoginResponse;
import com.workpulse.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Arrays;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication endpoints")
public class AuthController {

    private static final String REFRESH_COOKIE_NAME = "workpulse_refresh";

    private final AuthService authService;

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    @Value("${app.auth.refresh-token-expiration-days:7}")
    private long refreshTokenExpirationDays;

    @Value("${app.auth.refresh-cookie-secure:false}")
    private boolean refreshCookieSecure;

    @Value("${app.auth.refresh-cookie-same-site:Lax}")
    private String refreshCookieSameSite;

    @PostMapping("/login")
    @Operation(summary = "Login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        ResponseEntity.BodyBuilder result = ResponseEntity.ok();
        if (response.refreshToken() != null) {
            result.header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString());
        }
        return result.body(response);
    }

    @PostMapping("/mfa/verify-login")
    @Operation(summary = "Complete login using an authenticator or one-time recovery code")
    public ResponseEntity<LoginResponse> verifyMfaLogin(@Valid @RequestBody MfaLoginRequest request) {
        LoginResponse response = authService.verifyMfa(request.challengeToken(), request.code());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString())
                .body(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new access token")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String refreshToken,
            @RequestHeader(value = HttpHeaders.ORIGIN, required = false) String origin
    ) {
        validateRefreshOrigin(origin);
        LoginResponse response = authService.refresh(refreshToken == null ? "" : refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(response.refreshToken()).toString())
                .body(response);
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revoke the current user's sessions")
    public ResponseEntity<Void> logout() {
        authService.logout();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
                .build();
    }

    private void validateRefreshOrigin(String origin) {
        if (origin == null || origin.isBlank()) {
            return;
        }

        boolean allowed = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .anyMatch(origin::equals);

        if (!allowed) {
            throw new AccessDeniedException("Refresh requests from this origin are not allowed.");
        }
    }

    private ResponseCookie refreshCookie(String value) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/api/v1/auth")
                .maxAge(Duration.ofDays(refreshTokenExpirationDays))
                .build();
    }

    private ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(refreshCookieSecure)
                .sameSite(refreshCookieSameSite)
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}
