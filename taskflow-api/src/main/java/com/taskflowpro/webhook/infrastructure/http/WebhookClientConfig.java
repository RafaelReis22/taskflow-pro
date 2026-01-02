package com.taskflowpro.webhook.infrastructure.http;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class WebhookClientConfig {

    @Bean
    RestClient webhookRestClient() {
        return RestClient.builder()
            .defaultHeader("Content-Type", "application/json")
            .build();
    }
}
