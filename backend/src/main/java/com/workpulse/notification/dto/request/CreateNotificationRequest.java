package com.workpulse.notification.dto.request;

import com.workpulse.notification.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateNotificationRequest(

        @NotBlank(message = "Title is required.")
        String title,

        @NotBlank(message = "Message is required.")
        String message,

        @NotNull(message = "Notification type is required.")
        NotificationType type,

        @NotNull(message = "User id is required.")
        UUID userId

) {
}