package com.workpulse.role.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record UpdateRoleRequest(

        @NotBlank(message = "Role name is required.")
        @Size(max = 100, message = "Role name cannot exceed 100 characters.")
        String name,

        @Size(max = 255, message = "Description cannot exceed 255 characters.")
        String description,

        @NotEmpty(message = "At least one permission must be selected.")
        Set<UUID> permissionIds

) {
}