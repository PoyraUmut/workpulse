package com.workpulse.notification.controller;

import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.dto.response.NotificationResponse;
import com.workpulse.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public NotificationResponse create(
            @Valid @RequestBody CreateNotificationRequest request
    ) {

        return notificationService.create(request);
    }

    @GetMapping
    public Page<NotificationResponse> findAll(Pageable pageable) {

        return notificationService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public NotificationResponse findById(
            @PathVariable UUID id
    ) {

        return notificationService.findById(id);
    }

    @PatchMapping("/{id}/read")
    public NotificationResponse markAsRead(
            @PathVariable UUID id
    ) {

        return notificationService.markAsRead(id);
    }

    @GetMapping("/unread-count")
    public long getUnreadCount() {

        return notificationService.getUnreadCount();
    }

    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {

        notificationService.delete(id);
    }

}