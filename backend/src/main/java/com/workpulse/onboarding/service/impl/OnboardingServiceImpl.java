package com.workpulse.onboarding.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.branch.entity.Branch;
import com.workpulse.branch.enums.BranchStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.department.entity.Department;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.onboarding.dto.request.OnboardingRequest;
import com.workpulse.onboarding.dto.response.OnboardingResponse;
import com.workpulse.onboarding.service.OnboardingService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.enums.OrganizationStatus;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.organizationSettings.service.OrganizationSettingsInitializationService;
import com.workpulse.role.service.RoleInitializationService;
import com.workpulse.subscription.service.SubscriptionService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OnboardingServiceImpl implements OnboardingService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationSettingsInitializationService organizationSettingsInitializationService;
    private final RoleInitializationService roleInitializationService;
    private final DepartmentRepository departmentRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final SubscriptionService subscriptionService;

    @Override
    @Transactional
    public OnboardingResponse createWorkspace(OnboardingRequest request) {

        log.info("Onboarding new workspace. Company: {}, Email: {}", request.companyName(), request.email());

        if (organizationRepository.existsByEmail(request.email())) {
            throw new BusinessException("An organization with this email already exists.");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new BusinessException("An account with this email already exists.");
        }

        Organization organization = new Organization();
        organization.setName(request.companyName());
        organization.setEmail(request.email());
        organization.setPhone("N/A");
        organization.setTimezone("Europe/Istanbul");
        organization.setCurrency("TRY");
        organization.setStatus(OrganizationStatus.ACTIVE);

        Organization savedOrg = organizationRepository.save(organization);
        subscriptionService.initializeTrial(savedOrg);

        organizationSettingsInitializationService.initializeDefaultSettings(savedOrg);
        roleInitializationService.initializeDefaultRoles(savedOrg);

        Branch defaultBranch = new Branch();
        defaultBranch.setName("Merkez");
        defaultBranch.setStatus(BranchStatus.ACTIVE);
        defaultBranch.setOrganization(savedOrg);
        branchRepository.save(defaultBranch);

        Department defaultDepartment = new Department();
        defaultDepartment.setName("Genel");
        defaultDepartment.setDescription("Varsayılan departman");
        defaultDepartment.setStatus(com.workpulse.department.enums.DepartmentStatus.ACTIVE);
        defaultDepartment.setOrganization(savedOrg);

        departmentRepository.save(defaultDepartment);

        User ownerUser = new User();
        ownerUser.setEmail(request.email());
        ownerUser.setFullName(request.ownerFullName().trim());
        ownerUser.setPassword(passwordEncoder.encode(request.password()));
        ownerUser.setRole(UserRole.ADMIN);
        ownerUser.setEnabled(true);
        ownerUser.setOrganizationOwner(true);
        ownerUser.setOrganization(savedOrg);

        User savedUser = userRepository.save(ownerUser);

        auditLogService.log(
                savedOrg,
                savedUser,
                AuditModule.AUTH,
                AuditAction.CREATE,
                savedUser.getId(),
                "Workspace created. Owner account activated: " + savedUser.getEmail()
        );

        log.info("Workspace created successfully. Organization Id: {}, Owner Id: {}", savedOrg.getId(), savedUser.getId());

        return new OnboardingResponse(
                savedOrg.getId(),
                savedUser.getId()
        );
    }
}
