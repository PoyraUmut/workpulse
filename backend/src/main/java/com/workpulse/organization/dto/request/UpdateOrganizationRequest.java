package com.workpulse.organization.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateOrganizationRequest(

        @NotBlank(message = "Organization name is required")
        String name,

        @Email(message = "Invalid email format")
        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Timezone is required")
        String timezone,

        @NotBlank(message = "Currency is required")
        String currency

) {
}