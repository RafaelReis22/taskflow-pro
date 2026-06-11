package com.taskflowpro.billing.application.port.out;

import com.taskflowpro.billing.domain.entity.Subscription;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository {
    Subscription save(Subscription subscription);
    Optional<Subscription> findByOrganizationId(UUID organizationId);
    Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId);
    List<Subscription> findAll();
}
