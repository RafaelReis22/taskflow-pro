package com.taskflowpro.webhook.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.webhook.application.event.WebhookDispatchEvent;
import com.taskflowpro.webhook.application.port.out.WebhookDeliveryRepositoryPort;
import com.taskflowpro.webhook.application.port.out.WebhookHttpClientPort;
import com.taskflowpro.webhook.application.port.out.WebhookRepositoryPort;
import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("WebhookDispatcherService")
class WebhookDispatcherServiceTest {

    @Mock
    private WebhookRepositoryPort webhookRepository;

    @Mock
    private WebhookDeliveryRepositoryPort deliveryRepository;

    @Mock
    private WebhookHttpClientPort httpClient;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private WebhookDispatcherService dispatcherService;

    @Nested
    @DisplayName("handleDispatchEvent")
    class HandleDispatchEvent {

        @Test
        @DisplayName("deve entregar evento para webhook que escuta o tipo")
        void deveEntregarEventoParaWebhookAtivo() {
            UUID orgId = UUID.randomUUID();
            String eventType = "task.created";

            Webhook webhook = Webhook.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .name("Webhook de teste")
                .url("https://example.com/hook")
                .secret("secret")
                .status(WebhookStatus.ACTIVE)
                .events(eventType)
                .createdBy(UUID.randomUUID())
                .build();

            WebhookDispatchEvent event = new WebhookDispatchEvent(
                this, orgId, eventType, Map.of("id", "123"));

            when(webhookRepository.findActiveByOrganizationId(orgId)).thenReturn(List.of(webhook));
            when(httpClient.send(any(), any(), any(), any()))
                .thenReturn(new WebhookHttpClientPort.DeliveryResult(true, 200, "OK"));

            dispatcherService.handleDispatchEvent(event);

            verify(httpClient).send(eq("https://example.com/hook"), eq("secret"), eq(eventType), any());
            verify(deliveryRepository).save(any());
        }

        @Test
        @DisplayName("não deve entregar evento para webhook que não escuta o tipo")
        void naoDeveEntregarEventoParaWebhookSemEsseEvento() {
            UUID orgId = UUID.randomUUID();

            Webhook webhook = Webhook.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .name("Webhook de teste")
                .url("https://example.com/hook")
                .secret("secret")
                .status(WebhookStatus.ACTIVE)
                .events("task.deleted")
                .createdBy(UUID.randomUUID())
                .build();

            WebhookDispatchEvent event = new WebhookDispatchEvent(
                this, orgId, "task.created", Map.of("id", "123"));

            when(webhookRepository.findActiveByOrganizationId(orgId)).thenReturn(List.of(webhook));

            dispatcherService.handleDispatchEvent(event);

            verify(httpClient, never()).send(any(), any(), any(), any());
            verify(deliveryRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve registrar falha quando HTTP retorna status de erro")
        void deveRegistrarFalhaEmEntregaMalSucedida() {
            UUID orgId = UUID.randomUUID();
            String eventType = "task.created";

            Webhook webhook = Webhook.builder()
                .id(UUID.randomUUID())
                .organizationId(orgId)
                .name("Webhook de teste")
                .url("https://example.com/hook")
                .secret("secret")
                .status(WebhookStatus.ACTIVE)
                .events(eventType)
                .createdBy(UUID.randomUUID())
                .build();

            WebhookDispatchEvent event = new WebhookDispatchEvent(
                this, orgId, eventType, Map.of("id", "456"));

            when(webhookRepository.findActiveByOrganizationId(orgId)).thenReturn(List.of(webhook));
            when(httpClient.send(any(), any(), any(), any()))
                .thenReturn(new WebhookHttpClientPort.DeliveryResult(false, 500, "Internal Server Error"));

            dispatcherService.handleDispatchEvent(event);

            verify(deliveryRepository).save(any());
        }

        @Test
        @DisplayName("não deve tentar entregar quando não há webhooks registrados")
        void naoDeveEntregarSemWebhooks() {
            UUID orgId = UUID.randomUUID();
            WebhookDispatchEvent event = new WebhookDispatchEvent(
                this, orgId, "task.created", Map.of());

            when(webhookRepository.findActiveByOrganizationId(orgId)).thenReturn(List.of());

            dispatcherService.handleDispatchEvent(event);

            verify(httpClient, never()).send(any(), any(), any(), any());
        }
    }
}
