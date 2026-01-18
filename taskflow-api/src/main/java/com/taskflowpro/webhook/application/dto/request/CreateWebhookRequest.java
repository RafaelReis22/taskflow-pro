package com.taskflowpro.webhook.application.dto.request;

import com.taskflowpro.webhook.domain.enums.WebhookEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;
import java.util.UUID;

public record CreateWebhookRequest(
    @NotBlank @Size(max = 255) String name,
    @NotBlank @URL String url,
    @NotEmpty List<WebhookEventType> events,
    UUID projectId
) {
    public CreateWebhookRequest {
        events = events != null ? List.copyOf(events) : List.of();
    }
}
