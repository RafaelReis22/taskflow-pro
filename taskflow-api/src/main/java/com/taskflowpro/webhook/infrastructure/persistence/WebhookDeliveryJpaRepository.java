package com.taskflowpro.webhook.infrastructure.persistence;

import com.taskflowpro.webhook.domain.entity.WebhookDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface WebhookDeliveryJpaRepository extends JpaRepository<WebhookDelivery, UUID> {

    @Query("SELECT d FROM WebhookDelivery d "
        + "WHERE d.webhook.id = :webhookId "
        + "ORDER BY d.createdAt DESC")
    List<WebhookDelivery> findAllByWebhookId(@Param("webhookId") UUID webhookId);
}
