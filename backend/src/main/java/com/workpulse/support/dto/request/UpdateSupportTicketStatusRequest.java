package com.workpulse.support.dto.request;

import com.workpulse.support.enums.SupportTicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSupportTicketStatusRequest(
        @NotNull SupportTicketStatus status
) {
}
