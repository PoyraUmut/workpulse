package com.workpulse.role.service.impl;

import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.organization.entity.Organization;
import com.workpulse.permission.PermissionConstants;
import com.workpulse.permission.entity.Permission;
import com.workpulse.permission.repository.PermissionRepository;
import com.workpulse.role.RoleConstants;
import com.workpulse.role.entity.Role;
import com.workpulse.role.repository.RoleRepository;
import com.workpulse.role.service.RoleInitializationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoleInitializationServiceImpl implements RoleInitializationService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Override
    public void initializeDefaultRoles(Organization organization) {

        createRoleIfNotExists(
                organization,
                RoleConstants.ADMIN,
                RoleConstants.ADMIN_DESCRIPTION,
                true,
                permissionRepository.findAll()
        );

        createRoleIfNotExists(
                organization,
                RoleConstants.MANAGER,
                RoleConstants.MANAGER_DESCRIPTION,
                true,
                getPermissions(
                        Set.of(
                                PermissionConstants.EMPLOYEE_READ,
                                PermissionConstants.EMPLOYEE_CREATE,
                                PermissionConstants.EMPLOYEE_UPDATE,
                                PermissionConstants.DEPARTMENT_READ,
                                PermissionConstants.LEAVE_READ,
                                PermissionConstants.LEAVE_APPROVE,
                                PermissionConstants.DOCUMENT_READ,
                                PermissionConstants.DOCUMENT_UPLOAD,
                                PermissionConstants.REPORT_VIEW
                        )
                )
        );

        createRoleIfNotExists(
                organization,
                RoleConstants.EMPLOYEE,
                RoleConstants.EMPLOYEE_DESCRIPTION,
                true,
                getPermissions(
                        Set.of(
                                PermissionConstants.EMPLOYEE_READ,
                                PermissionConstants.LEAVE_CREATE,
                                PermissionConstants.DOCUMENT_READ,
                                PermissionConstants.DOCUMENT_UPLOAD
                        )
                )
        );

        log.info(
                "Default roles initialized. Organization Id: {}",
                organization.getId()
        );
    }

    private void createRoleIfNotExists(
            Organization organization,
            String name,
            String description,
            boolean systemRole,
            List<Permission> permissions
    ) {

        if (roleRepository.existsByOrganizationIdAndName(
                organization.getId(),
                name
        )) {
            return;
        }

        Role role = new Role();

        role.setOrganization(organization);
        role.setName(name);
        role.setDescription(description);
        role.setSystemRole(systemRole);
        role.setPermissions(permissions.stream().collect(Collectors.toSet()));

        roleRepository.save(role);
    }

    private List<Permission> getPermissions(Set<String> permissionNames) {

        List<Permission> permissions = permissionNames.stream()
                .map(name -> permissionRepository.findByName(name)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Permission not found: " + name
                                )))
                .toList();

        if (permissions.size() != permissionNames.size()) {
            throw new IllegalStateException(
                    "Some default permissions could not be loaded."
            );
        }

        return permissions;
    }

}