package com.workpulse.auth.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceLogoutTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private TenantService tenantService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void logoutIncrementsTokenVersionAndAuditsTheRevocation() {
        UUID userId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        Organization organization = mock(Organization.class);
        User user = mock(User.class);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(user));
        when(user.getTokenVersion()).thenReturn(3);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn("admin@workpulse.test");
        when(user.getOrganization()).thenReturn(organization);

        authService.logout();

        verify(user).setTokenVersion(4);
        verify(refreshTokenService).revokeAll(user);
        verify(userRepository).save(user);
        verify(auditLogService).log(
                organization,
                user,
                AuditModule.AUTH,
                AuditAction.LOGOUT,
                userId,
                "User logged out: admin@workpulse.test"
        );
    }
}
