package com.taskflowpro.webhook.infrastructure.persistence;

import com.taskflowpro.webhook.application.port.out.WebhookDeliveryRepositoryPort;
import com.taskflowpro.webhook.domain.entity.WebhookDelivery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebhookDeliveryRepositoryAdapter implements WebhookDeliveryRepositoryPort {

    private final WebhookDeliveryJpaRepository jpa;

    @Override
    public WebhookDelivery save(WebhookDelivery delivery) {
        return jpa.save(delivery);
    }

    @Override
    public List<WebhookDelivery> findAllByWebhookId(UUID webhookId) {
        return jpa.findAllByWebhookId(webhookId);
    }
}
