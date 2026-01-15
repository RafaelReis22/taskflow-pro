package com.taskflowpro.webhook.application.port.out;

import com.taskflowpro.webhook.domain.entity.WebhookDelivery;

import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryRepositoryPort {
    WebhookDelivery save(WebhookDelivery delivery);
    List<WebhookDelivery> findAllByWebhookId(UUID webhookId);
}
