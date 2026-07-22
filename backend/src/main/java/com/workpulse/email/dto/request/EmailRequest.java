package com.workpulse.email.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record EmailRequest(

        @NotBlank(message = "Recipient email is required.")
        @Email(message = "Recipient email must be valid.")
        String to,

        @NotBlank(message = "Subject is required.")
        String subject,

        @NotBlank(message = "Email body is required.")
        String body

) {
}