package com.taskflowpro.webhook.application.port.out;

import com.taskflowpro.webhook.domain.entity.Webhook;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookRepositoryPort {
    Webhook save(Webhook webhook);
    Optional<Webhook> findByIdAndOrganizationId(UUID id, UUID organizationId);
    List<Webhook> findAllByOrganizationId(UUID organizationId);
    List<Webhook> findActiveByOrganizationId(UUID organizationId);
    void delete(UUID id);
}
