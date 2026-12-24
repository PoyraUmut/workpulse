package com.workpulse.invitation.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.email.dto.request.EmailRequest;
import com.workpulse.email.service.EmailService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.invitation.entity.InvitationToken;
import com.workpulse.invitation.repository.InvitationTokenRepository;
import com.workpulse.invitation.service.InvitationService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvitationServiceImpl implements InvitationService {

    private final InvitationTokenRepository invitationTokenRepository;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.invitation.expiry-hours:24}")
    private int expiryHours;

    @Value("${app.frontend.invitation-url:http://localhost:5173/invite}")
    private String invitationUrl;

    @Override
    public InvitationToken createInvitation(Employee employee, Organization organization) {

        InvitationToken token = new InvitationToken();

        token.setOrganization(organization);
        token.setEmployee(employee);
        token.setToken(UUID.randomUUID().toString());
        token.setExpiresAt(LocalDateTime.now().plusHours(expiryHours));
        token.setUsed(false);

        InvitationToken saved = invitationTokenRepository.save(token);

        log.info("Invitation created for employee: {}. Id: {}", employee.getEmail(), employee.getId());

        sendInvitation(saved, employee, organization);

        return saved;
    }

    @Override
    @Transactional
    public void activate(String tokenValue, String password) {
        InvitationToken invitation = invitationTokenRepository
                .findByToken(tokenValue)
                .orElseThrow(() -> new BusinessException("Invitation link is invalid or expired."));

        if (Boolean.TRUE.equals(invitation.getUsed())
                || !invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new BusinessException("Invitation link is invalid or expired.");
        }

        Employee employee = invitation.getEmployee();

        if (userRepository.existsByEmail(employee.getEmail())) {
            throw new BusinessException("An account already exists for this invitation.");
        }

        User user = new User();
        user.setEmail(employee.getEmail());
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(UserRole.EMPLOYEE);
        user.setEnabled(true);
        user.setOrganization(invitation.getOrganization());
        user.setEmployee(employee);

        userRepository.save(user);

        invitation.setUsed(true);
        invitationTokenRepository.save(invitation);
    }

    @Override
    public void sendInvitation(InvitationToken invitationToken, Employee employee, Organization organization) {

        String link = invitationUrl + "?token=" + invitationToken.getToken();

        try {
            emailService.sendEmail(new EmailRequest(
                    employee.getEmail(),
                    "WorkPulse Davetiyesi — Hesabınızı Aktifleştirin",
                    "Sayın " + employee.getFirstName() + ",\n\n"
                            + organization.getName()
                            + " adlı firmaya WorkPulse hesabınıza davet edildiniz.\n\n"
                            + "Hesabınızı aktifleştirmek için aşağıdaki bağlantıya tıklayınız:\n"
                            + link + "\n\n"
                            + "Bu bağlantı " + expiryHours
                            + " saat içerisinde geçerlidir."
            ));

            log.info("Invitation email sent to: {}", employee.getEmail());

        } catch (Exception e) {
            log.warn("Failed to send invitation email to: {}", employee.getEmail(), e);
        }
    }
}
