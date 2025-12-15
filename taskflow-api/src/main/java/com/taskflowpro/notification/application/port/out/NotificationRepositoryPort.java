package com.taskflowpro.notification.application.port.out;

import com.taskflowpro.notification.domain.entity.Notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepositoryPort {
    Notification save(Notification notification);
    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);
    List<Notification> findAllByUserId(UUID userId);
    long countUnreadByUserId(UUID userId);
    void markAllAsReadByUserId(UUID userId);
    void deleteByIdAndUserId(UUID id, UUID userId);
}
