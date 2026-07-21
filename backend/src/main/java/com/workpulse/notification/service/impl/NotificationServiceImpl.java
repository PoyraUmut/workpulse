package com.workpulse.notification.service.impl;

import com.workpulse.auth.entity.User;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.dto.response.NotificationResponse;
import com.workpulse.notification.entity.Notification;
import com.workpulse.notification.mapper.NotificationMapper;
import com.workpulse.notification.repository.NotificationRepository;
import com.workpulse.notification.service.NotificationService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final TenantService tenantService;

    @Override
    public NotificationResponse create(CreateNotificationRequest request) {

        log.info("Creating notification for user: {}", request.userId());

        UUID organizationId = tenantService.getOrganizationId();

        User user = userRepository
                .findByIdAndOrganization_Id(
                        request.userId(),
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        Organization organization = tenantService.getCurrentOrganization();

        Notification notification = NotificationMapper.toEntity(
                request,
                user,
                organization
        );

        Notification savedNotification = notificationRepository.save(notification);

        log.info("Notification created successfully. Id: {}", savedNotification.getId());

        return NotificationMapper.toResponse(savedNotification);
    }

    @Override
    public Page<NotificationResponse> findAll(Pageable pageable) {

        return notificationRepository
                .findAllByUser_IdOrderByCreatedAtDesc(
                        tenantService.getUserId(),
                        pageable
                )
                .map(NotificationMapper::toResponse);
    }

    @Override
    public NotificationResponse findById(UUID id) {

        return NotificationMapper.toResponse(getNotification(id));
    }

    @Override
    public NotificationResponse markAsRead(UUID id) {

        Notification notification = getNotification(id);

        if (!notification.getIsRead()) {
            NotificationMapper.markAsRead(notification);
            notificationRepository.save(notification);
        }

        return NotificationMapper.toResponse(notification);
    }

    @Override
    public void delete(UUID id) {

        notificationRepository.delete(getNotification(id));
    }

    @Override
    public long getUnreadCount() {

        return notificationRepository.countByUser_IdAndIsReadFalse(
                tenantService.getUserId()
        );
    }

    private Notification getNotification(UUID id) {

        return notificationRepository
                .findByIdAndUser_Id(
                        id,
                        tenantService.getUserId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Notification not found."));
    }

}