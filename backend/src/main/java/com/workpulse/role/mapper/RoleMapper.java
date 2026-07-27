package com.workpulse.role.mapper;

import com.workpulse.permission.entity.Permission;
import com.workpulse.role.dto.response.RoleResponse;
import com.workpulse.role.entity.Role;

import java.util.Set;
import java.util.stream.Collectors;

public final class RoleMapper {

    private RoleMapper() {
    }

    public static RoleResponse toResponse(Role role) {

        Set<RoleResponse.PermissionSummary> permissions = role.getPermissions()
                .stream()
                .map(RoleMapper::toPermissionSummary)
                .collect(Collectors.toSet());

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .systemRole(role.getSystemRole())
                .permissions(permissions)
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }

    private static RoleResponse.PermissionSummary toPermissionSummary(
            Permission permission
    ) {

        return RoleResponse.PermissionSummary.builder()
                .id(permission.getId())
                .name(permission.getName())
                .build();
    }

}