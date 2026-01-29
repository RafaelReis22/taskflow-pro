package com.taskflowpro.webhook.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.webhook.application.event.WebhookDispatchEvent;
import com.taskflowpro.webhook.application.port.out.WebhookDeliveryRepositoryPort;
import com.taskflowpro.webhook.application.port.out.WebhookHttpClientPort;
import com.taskflowpro.webhook.application.port.out.WebhookRepositoryPort;
import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.entity.WebhookDelivery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookDispatcherService {

    private final WebhookRepositoryPort webhookRepository;
    private final WebhookDeliveryRepositoryPort deliveryRepository;
    private final WebhookHttpClientPort httpClient;
    private final ObjectMapper objectMapper;

    @Async
    @EventListener
    public void handleDispatchEvent(WebhookDispatchEvent event) {
        List<Webhook> candidates = webhookRepository.findActiveByOrganizationId(event.getOrganizationId());

        for (Webhook webhook : candidates) {
            if (!webhook.listensTo(event.getEventType())) {
                continue;
            }
            dispatch(webhook, event.getEventType(), event.getPayload());
        }
    }

    private void dispatch(Webhook webhook, String eventType, Object payloadObj) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(payloadObj);
        } catch (JsonProcessingException e) {
            log.error("Falha ao serializar payload para webhook id={}", webhook.getId(), e);
            return;
        }

        WebhookDelivery delivery = WebhookDelivery.builder()
            .webhook(webhook)
            .eventType(eventType)
            .payload(payload)
            .build();

        try {
            WebhookHttpClientPort.DeliveryResult result =
                httpClient.send(webhook.getUrl(), webhook.getSecret(), eventType, payload);

            if (result.success()) {
                delivery.recordSuccess(result.statusCode(), result.body());
                log.info("Webhook entregue: webhookId={} event={}", webhook.getId(), eventType);
            } else {
                delivery.recordFailure(result.statusCode(), result.body());
                if (delivery.getStatus().isTerminal()) {
                    webhook.markFailed();
                    webhookRepository.save(webhook);
                }
                log.warn("Entrega de webhook falhou: webhookId={} status={}", webhook.getId(), result.statusCode());
            }
        } catch (Exception e) {
            delivery.recordFailure(null, e.getMessage());
            log.error("Erro ao entregar webhook id={}", webhook.getId(), e);
        }

        deliveryRepository.save(delivery);
    }
}
