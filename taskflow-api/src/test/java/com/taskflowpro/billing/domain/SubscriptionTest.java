package com.taskflowpro.billing.domain;

import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Subscription")
class SubscriptionTest {

    private Subscription novaAssinatura(SubscriptionStatus status) {
        return Subscription.builder()
                .organizationId(UUID.randomUUID())
                .plan(PlanTier.FREE)
                .status(status)
                .build();
    }

    @Nested
    @DisplayName("isActive")
    class IsActive {

        @Test
        @DisplayName("deve retornar true para status ACTIVE")
        void deveRetornarTrueParaActive() {
            assertThat(novaAssinatura(SubscriptionStatus.ACTIVE).isActive()).isTrue();
        }

        @Test
        @DisplayName("deve retornar true para status TRIALING")
        void deveRetornarTrueParaTrialing() {
            assertThat(novaAssinatura(SubscriptionStatus.TRIALING).isActive()).isTrue();
        }

        @Test
        @DisplayName("deve retornar false para status CANCELED")
        void deveRetornarFalseParaCanceled() {
            assertThat(novaAssinatura(SubscriptionStatus.CANCELED).isActive()).isFalse();
        }

        @Test
        @DisplayName("deve retornar false para status PAST_DUE")
        void deveRetornarFalseParaPastDue() {
            assertThat(novaAssinatura(SubscriptionStatus.PAST_DUE).isActive()).isFalse();
        }
    }

    @Nested
    @DisplayName("withPlan")
    class WithPlan {

        @Test
        @DisplayName("deve criar nova instância com plano e status atualizados")
        void deveCriarNovaInstancia() {
            Subscription original = novaAssinatura(SubscriptionStatus.ACTIVE);
            Subscription atualizada = original.withPlan(PlanTier.PRO, SubscriptionStatus.TRIALING);

            assertThat(atualizada.getPlan()).isEqualTo(PlanTier.PRO);
            assertThat(atualizada.getStatus()).isEqualTo(SubscriptionStatus.TRIALING);
            assertThat(atualizada.getOrganizationId()).isEqualTo(original.getOrganizationId());
        }
    }

    @Nested
    @DisplayName("withStripeData")
    class WithStripeData {

        @Test
        @DisplayName("deve criar nova instância com dados Stripe")
        void deveCriarComDadosStripe() {
            Subscription original = novaAssinatura(SubscriptionStatus.ACTIVE);
            Instant inicio = Instant.now();
            Instant fim = inicio.plusSeconds(2592000L);

            Subscription atualizada = original.withStripeData("cus_123", "sub_456", inicio, fim);

            assertThat(atualizada.getStripeCustomerId()).isEqualTo("cus_123");
            assertThat(atualizada.getStripeSubscriptionId()).isEqualTo("sub_456");
            assertThat(atualizada.getCurrentPeriodStart()).isEqualTo(inicio);
            assertThat(atualizada.getCurrentPeriodEnd()).isEqualTo(fim);
            assertThat(atualizada.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(atualizada.getOrganizationId()).isEqualTo(original.getOrganizationId());
        }
    }

    @Nested
    @DisplayName("withCanceledAt")
    class WithCanceledAt {

        @Test
        @DisplayName("deve criar nova instância preservando os demais campos e definindo canceledAt")
        void deveCriarComCanceledAtPreservandoDemaisCampos() {
            Subscription original = Subscription.builder()
                    .organizationId(UUID.randomUUID())
                    .plan(PlanTier.PRO)
                    .status(SubscriptionStatus.ACTIVE)
                    .stripeCustomerId("cus_789")
                    .stripeSubscriptionId("sub_789")
                    .build();
            Instant canceladoEm = Instant.now();

            Subscription atualizada = original.withCanceledAt(canceladoEm);

            assertThat(atualizada.getCanceledAt()).isEqualTo(canceladoEm);
            assertThat(atualizada.getPlan()).isEqualTo(PlanTier.PRO);
            assertThat(atualizada.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
            assertThat(atualizada.getStripeCustomerId()).isEqualTo("cus_789");
            assertThat(atualizada.getStripeSubscriptionId()).isEqualTo("sub_789");
            assertThat(atualizada.getOrganizationId()).isEqualTo(original.getOrganizationId());
        }
    }
}
