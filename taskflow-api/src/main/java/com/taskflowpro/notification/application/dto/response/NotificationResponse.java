package com.taskflowpro.notification.application.dto.response;

import com.taskflowpro.notification.domain.entity.Notification;
import com.taskflowpro.notification.domain.enums.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    NotificationType type,
    String title,
    String message,
    String entityType,
    UUID entityId,
    boolean read,
    Instant readAt,
    Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
            n.getId(),
            n.getType(),
            n.getTitle(),
            n.getMessage(),
            n.getEntityType(),
            n.getEntityId(),
            n.isRead(),
            n.getReadAt(),
            n.getCreatedAt()
        );
    }
}
