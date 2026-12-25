package com.workpulse.support.dto.response;

import com.workpulse.auth.enums.UserRole;

import java.time.LocalDateTime;
import java.util.UUID;

public record SupportTicketMessageResponse(
        UUID id,
        UUID senderUserId,
        String senderEmail,
        UserRole senderRole,
        String message,
        LocalDateTime createdAt
) {
}
