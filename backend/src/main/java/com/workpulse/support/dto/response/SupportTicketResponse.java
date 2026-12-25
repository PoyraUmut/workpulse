package com.workpulse.support.dto.response;

import com.workpulse.support.enums.SupportTicketCategory;
import com.workpulse.support.enums.SupportTicketPriority;
import com.workpulse.support.enums.SupportTicketStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record SupportTicketResponse(
        UUID id,
        UUID organizationId,
        String organizationName,
        String subject,
        SupportTicketCategory category,
        SupportTicketPriority priority,
        SupportTicketStatus status,
        UUID createdByUserId,
        String createdByEmail,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
