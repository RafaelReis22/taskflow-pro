package com.taskflowpro.billing.infrastructure.persistence;

import com.taskflowpro.billing.domain.entity.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface SubscriptionJpaRepository extends JpaRepository<Subscription, UUID> {
    Optional<Subscription> findByOrganizationId(UUID organizationId);
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);
}
