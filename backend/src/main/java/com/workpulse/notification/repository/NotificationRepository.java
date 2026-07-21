package com.workpulse.notification.repository;

import com.workpulse.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findAllByUser_IdOrderByCreatedAtDesc(
            UUID userId,
            Pageable pageable
    );

    Optional<Notification> findByIdAndUser_Id(
            UUID id,
            UUID userId
    );

    long countByUser_IdAndIsReadFalse(UUID userId);

    Page<Notification> findAllByUser_IdAndIsReadOrderByCreatedAtDesc(
            UUID userId,
            Boolean isRead,
            Pageable pageable
    );

}