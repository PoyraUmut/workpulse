package com.workpulse.notification.mapper;

import com.workpulse.auth.entity.User;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.dto.response.NotificationResponse;
import com.workpulse.notification.entity.Notification;
import com.workpulse.organization.entity.Organization;

import java.time.LocalDateTime;

public class NotificationMapper {

    private NotificationMapper() {
    }

    public static Notification toEntity(
            CreateNotificationRequest request,
            User user,
            Organization organization
    ) {

        Notification notification = new Notification();

        notification.setTitle(request.title());
        notification.setMessage(request.message());
        notification.setType(request.type());

        notification.setIsRead(false);
        notification.setReadAt(null);

        notification.setUser(user);
        notification.setOrganization(organization);

        return notification;
    }

    public static NotificationResponse toResponse(Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.getIsRead(),
                notification.getReadAt(),
                notification.getUser().getId(),
                notification.getCreatedAt(),
                notification.getUpdatedAt()
        );
    }

    public static void markAsRead(Notification notification) {

        notification.setIsRead(true);
        notification.setReadAt(LocalDateTime.now());

    }

}