package com.workpulse.notification.service;

import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.dto.response.NotificationResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationService {

    NotificationResponse create(CreateNotificationRequest request);

    Page<NotificationResponse> findAll(Pageable pageable);

    NotificationResponse findById(UUID id);

    NotificationResponse markAsRead(UUID id);

    void delete(UUID id);

    long getUnreadCount();

}