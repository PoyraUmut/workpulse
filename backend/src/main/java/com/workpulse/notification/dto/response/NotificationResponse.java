package com.workpulse.notification.dto.response;

import com.workpulse.notification.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(

        UUID id,

        String title,

        String message,

        NotificationType type,

        Boolean isRead,

        LocalDateTime readAt,

        UUID userId,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}