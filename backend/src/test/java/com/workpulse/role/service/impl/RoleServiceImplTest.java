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
import com.workpulse.role.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import static org.mockito.Mockito.lenient;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {
    @Mock
    TenantService tenantService;
    @Mock
    RoleRepository roleRepository;
    @Mock
    PermissionRepository permissionRepository;
    @Mock
    AuditLogService auditLogService;
    @InjectMocks
    RoleServiceImpl roleService;

    @Test
    void create_shouldSaveRoleLogAuditAndReturnResponse_whenRequestIsValid() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID(), permissionId = UUID.randomUUID();
        CreateRoleRequest request = new CreateRoleRequest("MANAGER", "Manager role", Set.of(permissionId));
        Organization organization = mock(Organization.class);
        Permission permission = permission(permissionId, "EMPLOYEE_READ");
        Role savedRole = role(roleId, "MANAGER", "Manager role", false, Set.of(permission));
        ArgumentCaptor<Role> captor = ArgumentCaptor.forClass(Role.class);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.existsByOrganizationIdAndName(organizationId, request.name())).thenReturn(false);
        when(tenantService.getCurrentOrganization()).thenReturn(organization);
        when(permissionRepository.findAllById(request.permissionIds())).thenReturn(List.of(permission));
        when(roleRepository.save(any(Role.class))).thenReturn(savedRole);
        RoleResponse response = roleService.create(request);
        assertEquals(roleId, response.id());
        assertEquals("MANAGER", response.name());
        verify(tenantService).getOrganizationId();
        verify(roleRepository).existsByOrganizationIdAndName(organizationId, request.name());
        verify(tenantService).getCurrentOrganization();
        verify(permissionRepository).findAllById(request.permissionIds());
        verify(roleRepository).save(captor.capture());
        verify(auditLogService).log(AuditModule.ROLE, AuditAction.CREATE, roleId, "Role created: MANAGER");
        Role captured = captor.getValue();
        assertEquals(request.name(), captured.getName());
        assertEquals(request.description(), captured.getDescription());
        assertEquals(false, captured.getSystemRole());
        assertEquals(organization, captured.getOrganization());
        assertEquals(Set.of(permission), captured.getPermissions());
    }

    @Test
    void create_shouldThrowBusinessException_whenRoleNameAlreadyExists() {
        UUID organizationId = UUID.randomUUID();
        CreateRoleRequest request = new CreateRoleRequest("MANAGER", "Manager role", Set.of(UUID.randomUUID()));
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.existsByOrganizationIdAndName(organizationId, request.name())).thenReturn(true);
        BusinessException exception = assertThrows(BusinessException.class, () -> roleService.create(request));
        assertEquals("Role name already exists.", exception.getMessage());
        verify(roleRepository, never()).save(any(Role.class));
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void create_shouldThrowBusinessException_whenPermissionDoesNotExist() {
        UUID organizationId = UUID.randomUUID(), permissionId = UUID.randomUUID();
        CreateRoleRequest request = new CreateRoleRequest("MANAGER", "Manager role", Set.of(permissionId));
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.existsByOrganizationIdAndName(organizationId, request.name())).thenReturn(false);
        when(tenantService.getCurrentOrganization()).thenReturn(mock(Organization.class));
        when(permissionRepository.findAllById(request.permissionIds())).thenReturn(List.of());
        BusinessException exception = assertThrows(BusinessException.class, () -> roleService.create(request));
        assertEquals("One or more permissions were not found.", exception.getMessage());
        verify(roleRepository, never()).save(any(Role.class));
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findAll_shouldReturnMappedRolesForCurrentOrganization() {
        UUID organizationId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Role role = role(UUID.randomUUID(), "MANAGER", "Manager role", false, Set.of());
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findAllByOrganizationId(organizationId, pageable)).thenReturn(new PageImpl<>(List.of(role), pageable, 1));
        Page<RoleResponse> page = roleService.findAll(pageable);
        assertEquals(1, page.getTotalElements());
        assertEquals("MANAGER", page.getContent().getFirst().name());
        verify(tenantService).getOrganizationId();
        verify(roleRepository).findAllByOrganizationId(organizationId, pageable);
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void findById_shouldReturnMappedRole_whenRoleExists() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        Role role = role(roleId, "MANAGER", "Manager role", false, Set.of());
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.of(role));
        RoleResponse response = roleService.findById(roleId);
        assertEquals(roleId, response.id());
        assertEquals("MANAGER", response.name());
        verify(roleRepository).findByIdAndOrganizationId(roleId, organizationId);
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void findById_shouldThrowResourceNotFoundException_whenRoleDoesNotExist() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class, () -> roleService.findById(roleId));
        assertEquals("Role not found.", exception.getMessage());
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void update_shouldSaveRoleLogAuditAndReturnResponse_whenRequestIsValid() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID(), permissionId = UUID.randomUUID();
        UpdateRoleRequest request = new UpdateRoleRequest("ADMIN", "Admin role", Set.of(permissionId));
        Permission permission = permission(permissionId, "EMPLOYEE_READ");
        Role existing = role(roleId, "MANAGER", "Manager role", false, Set.of());
        Role updated = role(roleId, "ADMIN", "Admin role", false, Set.of(permission));
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.of(existing));
        when(roleRepository.existsByOrganizationIdAndName(organizationId, request.name())).thenReturn(false);
        when(permissionRepository.findAllById(request.permissionIds())).thenReturn(List.of(permission));
        when(roleRepository.save(existing)).thenReturn(updated);
        RoleResponse response = roleService.update(roleId, request);
        assertEquals("ADMIN", response.name());
        verify(existing).setName(request.name());
        verify(existing).setDescription(request.description());
        verify(existing).setPermissions(Set.of(permission));
        verify(roleRepository).save(existing);
        verify(auditLogService).log(AuditModule.ROLE, AuditAction.UPDATE, roleId, "Role updated: ADMIN");
    }

    @Test
    void update_shouldThrowBusinessException_whenAnotherRoleUsesName() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        UpdateRoleRequest request = new UpdateRoleRequest("ADMIN", "Admin role", Set.of(UUID.randomUUID()));
        Role role = role(roleId, "MANAGER", "Manager role", false, Set.of());
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.of(role));
        when(roleRepository.existsByOrganizationIdAndName(organizationId, request.name())).thenReturn(true);
        BusinessException exception = assertThrows(BusinessException.class, () -> roleService.update(roleId, request));
        assertEquals("Role name already exists.", exception.getMessage());
        verify(roleRepository, never()).save(any(Role.class));
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void update_shouldThrowResourceNotFoundException_whenRoleDoesNotExist() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> roleService.update(roleId, new UpdateRoleRequest("ADMIN", "Admin role", Set.of(UUID.randomUUID()))));
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void delete_shouldDeleteAndLogAudit_whenRoleIsNotSystemRole() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        Role role = role(roleId, "MANAGER", "Manager role", false, Set.of());
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.of(role));
        roleService.delete(roleId);
        verify(auditLogService).log(AuditModule.ROLE, AuditAction.DELETE, roleId, "Role deleted: MANAGER");
        verify(roleRepository).delete(role);
        verifyNoInteractions(permissionRepository);
    }

    @Test
    void delete_shouldThrowBusinessException_whenRoleIsSystemRole() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        Role role = role(roleId, "ADMIN", "Admin role", true, Set.of());
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.of(role));
        BusinessException exception = assertThrows(BusinessException.class, () -> roleService.delete(roleId));
        assertEquals("System roles cannot be deleted.", exception.getMessage());
        verify(roleRepository, never()).delete(any(Role.class));
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    @Test
    void delete_shouldThrowResourceNotFoundException_whenRoleDoesNotExist() {
        UUID organizationId = UUID.randomUUID(), roleId = UUID.randomUUID();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(roleRepository.findByIdAndOrganizationId(roleId, organizationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> roleService.delete(roleId));
        verify(roleRepository, never()).delete(any(Role.class));
        verifyNoInteractions(permissionRepository, auditLogService);
    }

    private Role role(UUID id, String name, String description, boolean systemRole, Set<Permission> permissions) {
        Role role = mock(Role.class);

        lenient().when(role.getId()).thenReturn(id);
        lenient().when(role.getName()).thenReturn(name);
        lenient().when(role.getDescription()).thenReturn(description);
        lenient().when(role.getSystemRole()).thenReturn(systemRole);
        lenient().when(role.getPermissions()).thenReturn(permissions);

        return role;
    }

    private Permission permission(UUID id, String name) {
        Permission permission = mock(Permission.class);

        lenient().when(permission.getId()).thenReturn(id);
        lenient().when(permission.getName()).thenReturn(name);

        return permission;
    }
}
