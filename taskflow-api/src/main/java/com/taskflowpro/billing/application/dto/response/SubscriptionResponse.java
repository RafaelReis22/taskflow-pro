package com.taskflowpro.billing.application.dto.response;

import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;

import java.time.Instant;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        UUID organizationId,
        PlanTier plan,
        String planDisplayName,
        SubscriptionStatus status,
        int maxMembers,
        int maxProjects,
        long maxStorageBytes,
        Instant currentPeriodEnd,
        Instant trialEndsAt,
        Instant cancelScheduledAt) {

    public static SubscriptionResponse from(Subscription s) {
        return new SubscriptionResponse(
                s.getId(),
                s.getOrganizationId(),
                s.getPlan(),
                s.getPlan().getDisplayName(),
                s.getStatus(),
                s.getPlan().getMaxMembers(),
                s.getPlan().getMaxProjects(),
                s.getPlan().getMaxStorageBytes(),
                s.getCurrentPeriodEnd(),
                s.getTrialEndsAt(),
                s.getCanceledAt());
    }
}
