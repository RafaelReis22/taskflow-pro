package com.taskflowpro.webhook.application.dto.request;

import com.taskflowpro.webhook.domain.enums.WebhookEventType;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

public record UpdateWebhookRequest(
    @Size(max = 255) String name,
    @URL String url,
    List<WebhookEventType> events,
    WebhookStatus status
) {
    public UpdateWebhookRequest {
        events = events != null ? List.copyOf(events) : null;
    }
}
