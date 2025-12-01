package com.taskflowpro.notification.application.dto.request;

import com.taskflowpro.notification.domain.enums.NotificationType;

import java.util.UUID;

public record CreateNotificationRequest(
    UUID userId,
    NotificationType type,
    String title,
    String message,
    String entityType,
    UUID entityId
) {}
