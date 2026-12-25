package com.workpulse.role.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.permission.entity.Permission;
import com.workpulse.permission.repository.PermissionRepository;
import com.workpulse.role.dto.request.CreateRoleRequest;
import com.workpulse.role.dto.request.UpdateRoleRequest;
import com.workpulse.role.dto.response.RoleResponse;
import com.workpulse.role.entity.Role;
import com.workpulse.role.mapper.RoleMapper;
import com.workpulse.role.repository.RoleRepository;
import com.workpulse.role.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoleServiceImpl implements RoleService {

    private final TenantService tenantService;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public RoleResponse create(CreateRoleRequest request) {

        UUID organizationId = tenantService.getOrganizationId();

        log.info(
                "Creating role: {} for organization: {}",
                request.name(),
                organizationId
        );

        if (roleRepository.existsByOrganizationIdAndName(
                organizationId,
                request.name()
        )) {

            log.warn(
                    "Role creation failed. Role already exists: {}",
                    request.name()
            );

            throw new BusinessException("Role name already exists.");
        }

        Organization organization = tenantService.getCurrentOrganization();

        Set<Permission> permissions = getPermissions(request.permissionIds());

        Role role = new Role();

        role.setName(request.name());
        role.setDescription(request.description());
        role.setSystemRole(false);
        role.setOrganization(organization);
        role.setPermissions(permissions);

        Role savedRole = roleRepository.save(role);

        auditLogService.log(
                AuditModule.ROLE,
                AuditAction.CREATE,
                savedRole.getId(),
                "Role created: " + savedRole.getName()
        );

        log.info(
                "Role created successfully. Id: {}",
                savedRole.getId()
        );

        return RoleMapper.toResponse(savedRole);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Page<RoleResponse> findAll(Pageable pageable) {

        UUID organizationId = tenantService.getOrganizationId();

        log.info(
                "Fetching roles. Organization: {}, Page: {}, Size: {}",
                organizationId,
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return roleRepository.findAllByOrganizationId(
                organizationId,
                pageable
        ).map(RoleMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public RoleResponse findById(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        log.info("Fetching role. Id: {}", id);

        Role role = getRoleById(id, organizationId);

        return RoleMapper.toResponse(role);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public RoleResponse update(UUID id, UpdateRoleRequest request) {

        UUID organizationId = tenantService.getOrganizationId();

        log.info("Updating role. Id: {}", id);

        Role role = getRoleById(id, organizationId);

        if (!role.getName().equals(request.name())
                && roleRepository.existsByOrganizationIdAndName(
                organizationId,
                request.name())) {

            throw new BusinessException("Role name already exists.");
        }

        Set<Permission> permissions = getPermissions(request.permissionIds());

        role.setName(request.name());
        role.setDescription(request.description());
        role.setPermissions(permissions);

        Role updatedRole = roleRepository.save(role);

        auditLogService.log(
                AuditModule.ROLE,
                AuditAction.UPDATE,
                updatedRole.getId(),
                "Role updated: " + updatedRole.getName()
        );

        log.info("Role updated successfully. Id: {}", id);

        return RoleMapper.toResponse(updatedRole);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void delete(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        log.info("Deleting role. Id: {}", id);

        Role role = getRoleById(id, organizationId);

        if (Boolean.TRUE.equals(role.getSystemRole())) {
            throw new BusinessException("System roles cannot be deleted.");
        }

        auditLogService.log(
                AuditModule.ROLE,
                AuditAction.DELETE,
                role.getId(),
                "Role deleted: " + role.getName()
        );

        roleRepository.delete(role);

        log.info("Role deleted successfully. Id: {}", id);
    }

    private Set<Permission> getPermissions(Set<UUID> permissionIds) {

        Set<Permission> permissions =
                StreamSupport.stream(
                                permissionRepository.findAllById(permissionIds).spliterator(),
                                false
                        )
                        .collect(Collectors.toSet());

        if (permissions.size() != permissionIds.size()) {

            throw new BusinessException(
                    "One or more permissions were not found."
            );
        }

        return permissions;
    }

    private Role getRoleById(
            UUID id,
            UUID organizationId
    ) {

        return roleRepository.findByIdAndOrganizationId(
                        id,
                        organizationId
                )
                .orElseThrow(() -> {

                    log.warn("Role not found. Id: {}", id);

                    return new ResourceNotFoundException(
                            "Role not found."
                    );
                });
    }

}