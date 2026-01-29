package com.taskflowpro.webhook.application.port.out;

public interface WebhookHttpClientPort {

    DeliveryResult send(String url, String secret, String eventType, String payload);

    record DeliveryResult(boolean success, Integer statusCode, String body) {}
}
