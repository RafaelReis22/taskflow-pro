package com.taskflowpro.webhook.infrastructure.persistence;

import com.taskflowpro.webhook.application.port.out.WebhookRepositoryPort;
import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebhookRepositoryAdapter implements WebhookRepositoryPort {

    private final WebhookJpaRepository jpa;

    @Override
    public Webhook save(Webhook webhook) {
        return jpa.save(webhook);
    }

    @Override
    public Optional<Webhook> findByIdAndOrganizationId(UUID id, UUID organizationId) {
        return jpa.findByIdAndOrganizationId(id, organizationId);
    }

    @Override
    public List<Webhook> findAllByOrganizationId(UUID organizationId) {
        return jpa.findAllByOrganizationId(organizationId);
    }

    @Override
    public List<Webhook> findActiveByOrganizationId(UUID organizationId) {
        return jpa.findByOrganizationIdAndStatus(organizationId, WebhookStatus.ACTIVE);
    }

    @Override
    public void delete(UUID id) {
        jpa.deleteById(id);
    }
}
