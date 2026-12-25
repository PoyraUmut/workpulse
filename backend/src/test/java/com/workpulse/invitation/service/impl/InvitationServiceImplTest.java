package com.workpulse.invitation.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.email.service.EmailOutboxService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.invitation.entity.InvitationToken;
import com.workpulse.invitation.repository.InvitationTokenRepository;
import com.workpulse.organization.entity.Organization;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InvitationServiceImplTest {

    private InvitationTokenRepository invitationTokenRepository;
    private EmailOutboxService emailOutboxService;
    private UserRepository userRepository;
    private RefreshTokenService refreshTokenService;
    private PasswordEncoder passwordEncoder;
    private EmployeeRepository employeeRepository;
    private TenantService tenantService;
    private InvitationServiceImpl invitationService;

    @BeforeEach
    void setUp() {
        invitationTokenRepository = mock(InvitationTokenRepository.class);
        emailOutboxService = mock(EmailOutboxService.class);
        userRepository = mock(UserRepository.class);
        refreshTokenService = mock(RefreshTokenService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        employeeRepository = mock(EmployeeRepository.class);
        tenantService = mock(TenantService.class);
        invitationService = new InvitationServiceImpl(
                invitationTokenRepository,
                emailOutboxService,
                userRepository,
                refreshTokenService,
                passwordEncoder,
                employeeRepository,
                tenantService
        );
    }

    @Test
    void createInvitationQueuesEmailWithStableIdempotencyKey() {
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);
        InvitationToken savedToken = mock(InvitationToken.class);
        UUID invitationId = UUID.randomUUID();
        when(employee.getEmail()).thenReturn("new.employee@workpulse.test");
        when(employee.getFirstName()).thenReturn("New");
        when(organization.getName()).thenReturn("WorkPulse Demo");
        when(invitationTokenRepository.save(any(InvitationToken.class))).thenReturn(savedToken);
        when(savedToken.getId()).thenReturn(invitationId);
        org.springframework.test.util.ReflectionTestUtils.setField(invitationService, "expiryHours", 24);
        org.springframework.test.util.ReflectionTestUtils.setField(invitationService, "invitationUrl", "https://app.workpulse.test/invite");

        invitationService.createInvitation(employee, organization);

        verify(emailOutboxService).enqueue(
                eq("new.employee@workpulse.test"),
                eq("WorkPulse Davetiyesi — Hesabınızı Aktifleştirin"),
                contains("https://app.workpulse.test/invite?token="),
                eq("invitation:" + invitationId)
        );
    }

    @Test
    void activatesEmployeeAccountWhenInvitationIsValid() {
        InvitationToken invitation = mock(InvitationToken.class);
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);

        when(invitationTokenRepository.findByToken(hashToken("valid-token")))
                .thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(false);
        when(invitation.getExpiresAt()).thenReturn(LocalDateTime.now().plusHours(1));
        when(invitation.getEmployee()).thenReturn(employee);
        when(invitation.getOrganization()).thenReturn(organization);
        when(employee.getEmail()).thenReturn("employee@workpulse.test");
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
        when(organization.getId()).thenReturn(UUID.randomUUID());
        when(userRepository.findByEmployee_IdAndOrganization_Id(employee.getId(), organization.getId())).thenReturn(Optional.empty());
        when(userRepository.existsByEmail("employee@workpulse.test")).thenReturn(false);
        when(passwordEncoder.encode("secure-password")).thenReturn("encoded-password");

        invitationService.activate("valid-token", "secure-password");

        var userCaptor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertEquals("employee@workpulse.test", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPassword());
        assertEquals(UserRole.EMPLOYEE, savedUser.getRole());
        assertTrue(savedUser.getEnabled());
        assertSame(employee, savedUser.getEmployee());
        assertSame(organization, savedUser.getOrganization());
        verify(invitation).setUsed(true);
        verify(invitationTokenRepository).save(invitation);
    }

    @Test
    void rejectsInvitationThatHasAlreadyBeenUsed() {
        InvitationToken invitation = mock(InvitationToken.class);

        when(invitationTokenRepository.findByToken(hashToken("used-token")))
                .thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> invitationService.activate("used-token", "secure-password")
        );

        verifyNoInteractions(userRepository, passwordEncoder);
        verify(invitationTokenRepository, never()).save(any());
    }

    @Test
    void rejectsExpiredInvitation() {
        InvitationToken invitation = mock(InvitationToken.class);

        when(invitationTokenRepository.findByToken(hashToken("expired-token")))
                .thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(false);
        when(invitation.getExpiresAt()).thenReturn(LocalDateTime.now().minusMinutes(1));

        assertThrows(
                BusinessException.class,
                () -> invitationService.activate("expired-token", "secure-password")
        );

        verifyNoInteractions(userRepository, passwordEncoder);
        verify(invitationTokenRepository, never()).save(any());
    }

    @Test
    void rejectsInvitationWhenAccountAlreadyExists() {
        InvitationToken invitation = mock(InvitationToken.class);
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);

        when(invitationTokenRepository.findByToken(hashToken("existing-token")))
                .thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(false);
        when(invitation.getExpiresAt()).thenReturn(LocalDateTime.now().plusHours(1));
        when(invitation.getEmployee()).thenReturn(employee);
        when(invitation.getOrganization()).thenReturn(organization);
        when(organization.getId()).thenReturn(UUID.randomUUID());
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
        when(employee.getEmail()).thenReturn("existing@workpulse.test");
        when(userRepository.findByEmployee_IdAndOrganization_Id(employee.getId(), organization.getId())).thenReturn(Optional.empty());
        when(userRepository.existsByEmail("existing@workpulse.test")).thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> invitationService.activate("existing-token", "secure-password")
        );

        verify(userRepository, never()).save(any());
        verify(invitationTokenRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
    @Test
    void reactivatesDisabledLinkedAccountWhenRehireInvitationIsValid() {
        InvitationToken invitation = mock(InvitationToken.class);
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);
        User linkedUser = mock(User.class);
        UUID employeeId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();

        when(invitationTokenRepository.findByToken(hashToken("rehire-token"))).thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(false);
        when(invitation.getExpiresAt()).thenReturn(LocalDateTime.now().plusHours(1));
        when(invitation.getEmployee()).thenReturn(employee);
        when(invitation.getOrganization()).thenReturn(organization);
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
        when(employee.getIsManager()).thenReturn(false);
        when(organization.getId()).thenReturn(organizationId);
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId)).thenReturn(Optional.of(linkedUser));
        when(linkedUser.getEnabled()).thenReturn(false);
        when(linkedUser.getTokenVersion()).thenReturn(7);
        when(passwordEncoder.encode("new-secure-password")).thenReturn("new-encoded-password");

        invitationService.activate("rehire-token", "new-secure-password");

        verify(linkedUser).setPassword("new-encoded-password");
        verify(linkedUser).setRole(UserRole.EMPLOYEE);
        verify(linkedUser).setEnabled(true);
        verify(linkedUser).setTokenVersion(8);
        verify(refreshTokenService).revokeAll(linkedUser);
        verify(userRepository).save(linkedUser);
        verify(invitation).setUsed(true);
        verify(invitationTokenRepository).save(invitation);
    }

    @Test
    void resendInvitationAllowsDisabledLinkedAccountForRehire() {
        UUID employeeId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID invitationId = UUID.randomUUID();
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);
        User linkedUser = mock(User.class);
        InvitationToken previousToken = mock(InvitationToken.class);
        InvitationToken savedToken = mock(InvitationToken.class);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId, organizationId)).thenReturn(Optional.of(employee));
        when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
        when(employee.getOrganization()).thenReturn(organization);
        when(employee.getEmail()).thenReturn("rehired@workpulse.test");
        when(employee.getFirstName()).thenReturn("Rehired");
        when(organization.getName()).thenReturn("WorkPulse Demo");
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId)).thenReturn(Optional.of(linkedUser));
        when(linkedUser.getEnabled()).thenReturn(false);
        when(invitationTokenRepository.findAllByEmployeeIdAndUsedFalse(employeeId)).thenReturn(List.of(previousToken));
        when(invitationTokenRepository.save(any(InvitationToken.class))).thenReturn(previousToken, savedToken);
        when(savedToken.getId()).thenReturn(invitationId);
        org.springframework.test.util.ReflectionTestUtils.setField(invitationService, "expiryHours", 24);
        org.springframework.test.util.ReflectionTestUtils.setField(invitationService, "invitationUrl", "https://app.workpulse.test/invite");

        invitationService.resendInvitation(employeeId);

        verify(previousToken).setUsed(true);
        verify(emailOutboxService).enqueue(
                eq("rehired@workpulse.test"),
                eq("WorkPulse Davetiyesi — Hesabınızı Aktifleştirin"),
                contains("https://app.workpulse.test/invite?token="),
                eq("invitation:" + invitationId)
        );
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

}
