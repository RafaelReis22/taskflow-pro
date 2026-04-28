package com.taskflowpro.webhook.infrastructure.persistence;

import com.taskflowpro.webhook.domain.entity.Webhook;
import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WebhookJpaRepository extends JpaRepository<Webhook, UUID> {

    Optional<Webhook> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<Webhook> findAllByOrganizationId(UUID organizationId);

    @Query("SELECT w FROM Webhook w WHERE w.organizationId = :orgId AND w.status = :status")
    List<Webhook> findByOrganizationIdAndStatus(
        @Param("orgId") UUID organizationId, @Param("status") WebhookStatus status);
}
