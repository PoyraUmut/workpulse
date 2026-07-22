package com.workpulse.email.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Map;

public record EmailTemplateRequest(

        @NotBlank(message = "Recipient email is required.")
        @Email(message = "Recipient email must be valid.")
        String to,

        @NotBlank(message = "Subject is required.")
        String subject,

        @NotBlank(message = "Template name is required.")
        String templateName,

        Map<String, Object> variables

) {
}