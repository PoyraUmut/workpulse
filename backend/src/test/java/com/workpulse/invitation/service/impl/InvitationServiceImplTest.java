package com.workpulse.invitation.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.email.service.EmailService;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InvitationServiceImplTest {

    private InvitationTokenRepository invitationTokenRepository;
    private EmailService emailService;
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private EmployeeRepository employeeRepository;
    private TenantService tenantService;
    private InvitationServiceImpl invitationService;

    @BeforeEach
    void setUp() {
        invitationTokenRepository = mock(InvitationTokenRepository.class);
        emailService = mock(EmailService.class);
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        employeeRepository = mock(EmployeeRepository.class);
        tenantService = mock(TenantService.class);
        invitationService = new InvitationServiceImpl(
                invitationTokenRepository,
                emailService,
                userRepository,
                passwordEncoder,
                employeeRepository,
                tenantService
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

        when(invitationTokenRepository.findByToken(hashToken("existing-token")))
                .thenReturn(Optional.of(invitation));
        when(invitation.getUsed()).thenReturn(false);
        when(invitation.getExpiresAt()).thenReturn(LocalDateTime.now().plusHours(1));
        when(invitation.getEmployee()).thenReturn(employee);
        when(employee.getEmail()).thenReturn("existing@workpulse.test");
        when(userRepository.existsByEmail("existing@workpulse.test")).thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> invitationService.activate("existing-token", "secure-password")
        );

        verify(userRepository, never()).save(any());
        verify(invitationTokenRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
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
