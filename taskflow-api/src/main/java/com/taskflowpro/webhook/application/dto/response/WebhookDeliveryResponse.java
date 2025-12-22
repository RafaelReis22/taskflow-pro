package com.taskflowpro.webhook.application.dto.response;

import com.taskflowpro.webhook.domain.entity.WebhookDelivery;
import com.taskflowpro.webhook.domain.enums.WebhookDeliveryStatus;

import java.time.Instant;
import java.util.UUID;

public record WebhookDeliveryResponse(
    UUID id,
    UUID webhookId,
    String eventType,
    WebhookDeliveryStatus status,
    Integer responseCode,
    int attempts,
    Instant lastAttemptAt,
    Instant deliveredAt,
    Instant createdAt
) {
    public static WebhookDeliveryResponse from(WebhookDelivery d) {
        return new WebhookDeliveryResponse(
            d.getId(),
            d.getWebhook().getId(),
            d.getEventType(),
            d.getStatus(),
            d.getResponseCode(),
            d.getAttempts(),
            d.getLastAttemptAt(),
            d.getDeliveredAt(),
            d.getCreatedAt()
        );
    }
}
