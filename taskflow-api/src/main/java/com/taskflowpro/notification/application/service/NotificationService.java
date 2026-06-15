package com.taskflowpro.notification.application.service;

import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import com.taskflowpro.notification.application.dto.response.NotificationResponse;
import com.taskflowpro.notification.application.dto.response.UnreadCountResponse;
import com.taskflowpro.notification.application.port.out.NotificationRepositoryPort;
import com.taskflowpro.notification.domain.entity.Notification;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepositoryPort notificationRepository;
    private final NotificationPublisher notificationPublisher;

    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        Notification notification = Notification.builder()
            .userId(request.userId())
            .type(request.type())
            .title(request.title())
            .message(request.message())
            .entityType(request.entityType())
            .entityId(request.entityId())
            .read(false)
            .build();
        NotificationResponse response = NotificationResponse.from(notificationRepository.save(notification));
        notificationPublisher.push(request.userId(), response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listByUser(UUID userId) {
        return notificationRepository.findAllByUserId(userId).stream()
            .map(NotificationResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse countUnread(UUID userId) {
        return new UnreadCountResponse(notificationRepository.countUnreadByUserId(userId));
    }

    @Transactional
    public NotificationResponse markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada"));
        notification.markAsRead();
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    @Transactional
    public void markAllAsRead(UUID userId) {
        notificationRepository.markAllAsReadByUserId(userId);
    }

    @Transactional
    public void delete(UUID notificationId, UUID userId) {
        notificationRepository.findByIdAndUserId(notificationId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Notificação não encontrada"));
        notificationRepository.deleteByIdAndUserId(notificationId, userId);
    }
}
