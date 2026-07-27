package com.workpulse.permission.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePermissionRequest {

    @NotBlank(message = "Permission name is required.")
    @Size(max = 100, message = "Permission name cannot exceed 100 characters.")
    private String name;

    @NotBlank(message = "Description is required.")
    @Size(max = 255, message = "Description cannot exceed 255 characters.")
    private String description;

}