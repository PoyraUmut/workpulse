package com.workpulse.auth.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.dto.request.LoginRequest;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.auth.dto.response.LoginResponse;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.AuthService;
import com.workpulse.auth.service.MfaService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.security.jwt.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final AuthenticationManager authenticationManager;
    private final AuditLogService auditLogService;
    private final TenantService tenantService;
    private final RefreshTokenService refreshTokenService;
    private final MfaService mfaService;

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.email());

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (BadCredentialsException ex) {
            log.warn("Login failed. Invalid credentials for: {}", request.email());
            throw new BusinessException("Invalid email or password.");
        }

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (Boolean.TRUE.equals(user.getMfaEnabled())) {
            return LoginResponse.mfaChallenge(jwtService.generateMfaChallengeToken(user));
        }

        if (isMfaRequired(user)) {
            return LoginResponse.mfaSetup(jwtService.generateMfaSetupToken(user));
        }

        return completeLogin(user);
    }

    @Override
    @Transactional
    public LoginResponse verifyMfa(String challengeToken, String code) {
        if (!jwtService.isMfaChallengeValid(challengeToken)) {
            throw new BusinessException("MFA challenge is invalid or has expired.");
        }

        UUID userId = jwtService.extractUserId(challengeToken);
        UUID organizationId = jwtService.extractOrganizationId(challengeToken);
        User user = userRepository.findByIdAndOrganization_Id(userId, organizationId)
                .orElseThrow(() -> new BusinessException("MFA challenge is invalid or has expired."));

        if (!Boolean.TRUE.equals(user.getEnabled())
                || !Boolean.TRUE.equals(user.getMfaEnabled())
                || !user.getEmail().equals(jwtService.extractUsername(challengeToken))
                || user.getTokenVersion() != jwtService.extractTokenVersion(challengeToken)
                || !mfaService.verifyLoginCode(userId, code)) {
            throw new BusinessException("Authenticator or recovery code is invalid.");
        }

        return completeLogin(user);
    }

    private boolean isMfaRequired(User user) {
        return Boolean.TRUE.equals(user.getOrganizationOwner())
                || user.getRole().name().equals("ADMIN");
    }

    private LoginResponse completeLogin(User user) {
        auditLogService.log(
                user.getOrganization(),
                user,
                AuditModule.AUTH,
                AuditAction.LOGIN,
                user.getId(),
                "User logged in: " + user.getEmail()
        );

        log.info("User logged in successfully. Id: {}", user.getId());

        String token = jwtService.generateToken(user);
        String refreshToken = refreshTokenService.issue(user);
        return new LoginResponse(token, "Bearer", refreshToken);
    }

    @Override
    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse refresh(String refreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(refreshToken);
        return new LoginResponse(
                jwtService.generateToken(rotation.user()),
                "Bearer",
                rotation.refreshToken()
        );
    }

    @Override
    @Transactional
    public void logout() {
        User user = userRepository.findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        user.setTokenVersion(Math.addExact(user.getTokenVersion(), 1));
        refreshTokenService.revokeAll(user);
        userRepository.save(user);

        auditLogService.log(
                user.getOrganization(),
                user,
                AuditModule.AUTH,
                AuditAction.LOGOUT,
                user.getId(),
                "User logged out: " + user.getEmail()
        );
    }
}
