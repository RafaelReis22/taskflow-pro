package com.taskflowpro.notification.infrastructure.persistence;

import com.taskflowpro.notification.application.port.out.NotificationRepositoryPort;
import com.taskflowpro.notification.domain.entity.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class NotificationRepositoryAdapter implements NotificationRepositoryPort {

    private final NotificationJpaRepository jpa;

    @Override
    public Notification save(Notification notification) {
        return jpa.save(notification);
    }

    @Override
    public Optional<Notification> findByIdAndUserId(UUID id, UUID userId) {
        return jpa.findByIdAndUserId(id, userId);
    }

    @Override
    public List<Notification> findAllByUserId(UUID userId) {
        return jpa.findAllByUserId(userId);
    }

    @Override
    public long countUnreadByUserId(UUID userId) {
        return jpa.countByUserIdAndReadFalse(userId);
    }

    @Override
    public void markAllAsReadByUserId(UUID userId) {
        jpa.markAllAsReadByUserId(userId);
    }

    @Override
    public void deleteByIdAndUserId(UUID id, UUID userId) {
        jpa.deleteByIdAndUserId(id, userId);
    }
}
