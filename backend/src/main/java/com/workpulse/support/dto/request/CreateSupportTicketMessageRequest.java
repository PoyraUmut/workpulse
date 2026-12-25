package com.workpulse.support.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSupportTicketMessageRequest(
        @NotBlank @Size(max = 4000) String message
) {
}
