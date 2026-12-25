package com.workpulse.support.dto.request;

import com.workpulse.support.enums.SupportTicketCategory;
import com.workpulse.support.enums.SupportTicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSupportTicketRequest(
        @NotBlank @Size(max = 150) String subject,
        @NotNull SupportTicketCategory category,
        @NotNull SupportTicketPriority priority,
        @NotBlank @Size(max = 4000) String message
) {
}
