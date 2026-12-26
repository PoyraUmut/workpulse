package com.workpulse.onboarding.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OnboardingRequest(

        @NotBlank(message = "Company name is required.")
        String companyName,

        @NotBlank(message = "Owner full name is required.")
        @Size(max = 120, message = "Owner full name must not exceed 120 characters.")
        String ownerFullName,

        @Email(message = "Email must be valid.")
        @NotBlank(message = "Email is required.")
        String email,

        @NotBlank(message = "Password is required.")
        String password

) {
}