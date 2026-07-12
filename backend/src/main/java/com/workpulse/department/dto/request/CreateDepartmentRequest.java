package com.workpulse.department.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateDepartmentRequest(

        @NotBlank(message = "Department name is required.")
        String name,

        String description,

        @NotNull(message = "Organization id is required.")
        UUID organizationId

) {
}