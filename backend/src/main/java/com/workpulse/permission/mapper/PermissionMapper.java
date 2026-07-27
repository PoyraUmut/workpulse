package com.workpulse.permission.mapper;

import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.response.PermissionResponse;
import com.workpulse.permission.entity.Permission;

public final class PermissionMapper {

    private PermissionMapper() {
    }

    public static Permission toEntity(CreatePermissionRequest request) {

        Permission permission = new Permission();

        permission.setName(request.getName());
        permission.setDescription(request.getDescription());

        return permission;
    }

    public static PermissionResponse toResponse(Permission permission) {

        return PermissionResponse.builder()
                .id(permission.getId())
                .name(permission.getName())
                .description(permission.getDescription())
                .createdAt(permission.getCreatedAt())
                .updatedAt(permission.getUpdatedAt())
                .build();
    }

}