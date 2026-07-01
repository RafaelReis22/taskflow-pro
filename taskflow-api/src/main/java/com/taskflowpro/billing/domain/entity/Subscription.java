package com.taskflowpro.billing.domain.entity;

import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false, unique = true)
    private UUID organizationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @ColumnTransformer(read = "plan::text", write = "?::plan_tier")
    @Builder.Default
    private PlanTier plan = PlanTier.FREE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @ColumnTransformer(read = "status::text", write = "?::subscription_status")
    @Builder.Default
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    @Column(name = "stripe_customer_id")
    private String stripeCustomerId;

    @Column(name = "stripe_subscription_id")
    private String stripeSubscriptionId;

    @Column(name = "current_period_start")
    private Instant currentPeriodStart;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    @Column(name = "trial_ends_at")
    private Instant trialEndsAt;

    @Column(name = "canceled_at")
    private Instant canceledAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public boolean isActive() {
        return status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.TRIALING;
    }

    public Subscription withPlan(PlanTier newPlan, SubscriptionStatus newStatus) {
        return Subscription.builder()
                .id(this.id)
                .organizationId(this.organizationId)
                .plan(newPlan)
                .status(newStatus)
                .stripeCustomerId(this.stripeCustomerId)
                .stripeSubscriptionId(this.stripeSubscriptionId)
                .currentPeriodStart(this.currentPeriodStart)
                .currentPeriodEnd(this.currentPeriodEnd)
                .trialEndsAt(this.trialEndsAt)
                .canceledAt(this.canceledAt)
                .build();
    }

    public Subscription withStripeData(String customerId, String subscriptionId,
                                        Instant periodStart, Instant periodEnd) {
        return Subscription.builder()
                .id(this.id)
                .organizationId(this.organizationId)
                .plan(this.plan)
                .status(SubscriptionStatus.ACTIVE)
                .stripeCustomerId(customerId)
                .stripeSubscriptionId(subscriptionId)
                .currentPeriodStart(periodStart)
                .currentPeriodEnd(periodEnd)
                .trialEndsAt(this.trialEndsAt)
                .canceledAt(this.canceledAt)
                .build();
    }

    public Subscription withCanceledAt(Instant canceledAt) {
        return Subscription.builder()
                .id(this.id)
                .organizationId(this.organizationId)
                .plan(this.plan)
                .status(this.status)
                .stripeCustomerId(this.stripeCustomerId)
                .stripeSubscriptionId(this.stripeSubscriptionId)
                .currentPeriodStart(this.currentPeriodStart)
                .currentPeriodEnd(this.currentPeriodEnd)
                .trialEndsAt(this.trialEndsAt)
                .canceledAt(canceledAt)
                .build();
    }
}
