package com.taskflowpro.webhook.application.dto.response;

import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record WebhookResponse(
    UUID id,
    UUID organizationId,
    UUID projectId,
    String name,
    String url,
    WebhookStatus status,
    List<String> events,
    Instant createdAt,
    Instant updatedAt
) {
    public WebhookResponse {
        events = events != null ? List.copyOf(events) : List.of();
    }

    public static WebhookResponse from(Webhook w) {
        return new WebhookResponse(
            w.getId(),
            w.getOrganizationId(),
            w.getProjectId(),
            w.getName(),
            w.getUrl(),
            w.getStatus(),
            w.getEventList(),
            w.getCreatedAt(),
            w.getUpdatedAt()
        );
    }
}
