package com.workpulse.invitation.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.email.service.EmailOutboxService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.invitation.entity.InvitationToken;
import com.workpulse.invitation.repository.InvitationTokenRepository;
import com.workpulse.invitation.service.InvitationService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.transaction.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvitationServiceImpl implements InvitationService {

    private final InvitationTokenRepository invitationTokenRepository;
    private final EmailOutboxService emailOutboxService;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;

    @Value("${app.invitation.expiry-hours:24}")
    private int expiryHours;

    @Value("${app.frontend.invitation-url:http://localhost:5173/invite}")
    private String invitationUrl;

    @Override
    @Transactional
    public InvitationToken createInvitation(Employee employee, Organization organization) {

        InvitationToken token = new InvitationToken();

        token.setOrganization(organization);
        token.setEmployee(employee);
        String rawToken = UUID.randomUUID().toString();
        token.setToken(hashToken(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusHours(expiryHours));
        token.setUsed(false);

        InvitationToken saved = invitationTokenRepository.save(token);

        log.info("Invitation created for employee: {}. Id: {}", employee.getEmail(), employee.getId());

        sendInvitation(saved, employee, organization, rawToken);

        return saved;
    }

    @Override
    @Transactional
    public void activate(String tokenValue, String password) {
        InvitationToken invitation = invitationTokenRepository
                .findByToken(hashToken(tokenValue))
                .orElseThrow(() -> new BusinessException("Invitation link is invalid or expired."));

        if (Boolean.TRUE.equals(invitation.getUsed())
                || !invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Invitation link is invalid or expired.");
        }

        Employee employee = invitation.getEmployee();
        if (employee.getStatus() != EmployeeStatus.ACTIVE) {
            throw new BusinessException("Only active employees can activate an account.");
        }

        User linkedUser = userRepository.findByEmployee_IdAndOrganization_Id(
                employee.getId(), invitation.getOrganization().getId()
        ).orElse(null);

        if (linkedUser != null) {
            if (Boolean.TRUE.equals(linkedUser.getEnabled())) {
                throw new BusinessException("An account already exists for this invitation.");
            }
            linkedUser.setPassword(passwordEncoder.encode(password));
            linkedUser.setRole(Boolean.TRUE.equals(employee.getIsManager()) ? UserRole.MANAGER : UserRole.EMPLOYEE);
            linkedUser.setEnabled(true);
            linkedUser.setTokenVersion(Math.addExact(linkedUser.getTokenVersion(), 1));
            refreshTokenService.revokeAll(linkedUser);
            userRepository.save(linkedUser);
        } else {
            if (userRepository.existsByEmail(employee.getEmail())) {
                throw new BusinessException("An account already exists for this invitation.");
            }
            User user = new User();
            user.setEmail(employee.getEmail());
            user.setPassword(passwordEncoder.encode(password));
            user.setRole(Boolean.TRUE.equals(employee.getIsManager()) ? UserRole.MANAGER : UserRole.EMPLOYEE);
            user.setEnabled(true);
            user.setOrganization(invitation.getOrganization());
            user.setEmployee(employee);
            userRepository.save(user);
        }

        invitation.setUsed(true);
        invitationTokenRepository.save(invitation);
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available.", ex);
        }
    }


    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void resendInvitation(UUID employeeId) {
        Employee employee = employeeRepository.findByIdAndOrganizationId(
                        employeeId, tenantService.getOrganizationId())
                .filter(value -> value.getStatus() == EmployeeStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active employee not found."));

        User linkedUser = userRepository.findByEmployee_IdAndOrganization_Id(
                employeeId, tenantService.getOrganizationId()
        ).orElse(null);
        if (linkedUser != null && Boolean.TRUE.equals(linkedUser.getEnabled())) {
            throw new BusinessException("An account already exists for this employee.");
        }
        if (linkedUser == null && userRepository.existsByEmail(employee.getEmail())) {
            throw new BusinessException("An account already exists for this employee.");
        }

        invitationTokenRepository.findAllByEmployeeIdAndUsedFalse(employeeId).forEach(token -> {
            token.setUsed(true);
            invitationTokenRepository.save(token);
        });

        createInvitation(employee, employee.getOrganization());
    }

    @Override
    public void sendInvitation(InvitationToken invitationToken, Employee employee, Organization organization, String rawToken) {

        String link = invitationUrl + "?token=" + rawToken;

        emailOutboxService.enqueue(
                employee.getEmail(),
                "WorkPulse Davetiyesi — Hesabınızı Aktifleştirin",
                "Sayın " + employee.getFirstName() + ",\n\n"
                        + organization.getName()
                        + " adlı firmaya WorkPulse hesabınıza davet edildiniz.\n\n"
                        + "Hesabınızı aktifleştirmek için aşağıdaki bağlantıya tıklayınız:\n"
                        + link + "\n\n"
                        + "Bu bağlantı " + expiryHours
                        + " saat içerisinde geçerlidir.",
                "invitation:" + invitationToken.getId()
        );
        log.info("Invitation email queued for: {}", employee.getEmail());
    }
}
