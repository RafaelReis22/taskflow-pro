package com.taskflowpro.billing.application.service;

import com.taskflowpro.billing.application.dto.response.CheckoutResponse;
import com.taskflowpro.billing.application.dto.response.SubscriptionResponse;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BillingService")
class BillingServiceTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    private BillingService billingService;

    @BeforeEach
    void setUp() {
        billingService = new BillingService(subscriptionRepository);
        ReflectionTestUtils.setField(billingService, "priceIdPro", "price_pro_123");
        ReflectionTestUtils.setField(billingService, "priceIdBusiness", "price_business_456");
        ReflectionTestUtils.setField(billingService, "frontendUrl", "http://localhost:3000");
        ReflectionTestUtils.setField(billingService, "stripeApiKey", "");
    }

    @Nested
    @DisplayName("buscarAssinatura")
    class BuscarAssinatura {

        @Test
        @DisplayName("retorna assinatura existente da organização")
        void deveRetornarAssinaturaExistente() {
            UUID orgId = UUID.randomUUID();
            Subscription assinatura = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.PRO)
                    .status(SubscriptionStatus.ACTIVE)
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinatura));

            SubscriptionResponse response = billingService.buscarAssinatura(orgId);

            assertThat(response.plan()).isEqualTo(PlanTier.PRO);
            assertThat(response.status()).isEqualTo(SubscriptionStatus.ACTIVE);
            verify(subscriptionRepository, never()).save(any());
        }

        @Test
        @DisplayName("cria assinatura FREE quando não existe")
        void deveCriarAssinaturaGratuitaQuandoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            Subscription novaAssinatura = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.FREE)
                    .status(SubscriptionStatus.ACTIVE)
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());
            when(subscriptionRepository.save(any())).thenReturn(novaAssinatura);

            SubscriptionResponse response = billingService.buscarAssinatura(orgId);

            assertThat(response.plan()).isEqualTo(PlanTier.FREE);
            verify(subscriptionRepository).save(any());
        }

        @Test
        @DisplayName("retorna limites corretos para plano PRO")
        void deveRetornarLimitesDoPlano() {
            UUID orgId = UUID.randomUUID();
            Subscription assinatura = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.PRO)
                    .status(SubscriptionStatus.ACTIVE)
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinatura));

            SubscriptionResponse response = billingService.buscarAssinatura(orgId);

            assertThat(response.maxMembers()).isEqualTo(20);
            assertThat(response.maxProjects()).isEqualTo(50);
        }
    }

    @Nested
    @DisplayName("criarCheckout")
    class CriarCheckout {

        @Test
        @DisplayName("lança exceção para plano FREE no checkout")
        void deveLancarExcecaoParaPlanoFree() {
            UUID orgId = UUID.randomUUID();

            assertThatThrownBy(() -> billingService.criarCheckout(orgId, "user@test.com", PlanTier.FREE))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("plano gratuito");
        }

        @Test
        @DisplayName("lança exceção SERVICE_UNAVAILABLE quando Stripe não configurado")
        void deveLancarExcecaoQuandoStripeNaoConfigurado() {
            UUID orgId = UUID.randomUUID();

            assertThatThrownBy(() -> billingService.criarCheckout(orgId, "user@test.com", PlanTier.PRO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Billing não configurado");
        }

        @Test
        @DisplayName("lança exceção ao tentar trocar para o mesmo plano já ativo")
        void deveLancarExcecaoAoTrocarParaMesmoPlano() {
            ReflectionTestUtils.setField(billingService, "stripeApiKey", "sk_test_123");
            UUID orgId = UUID.randomUUID();
            Subscription assinaturaPro = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.PRO)
                    .status(SubscriptionStatus.ACTIVE)
                    .stripeSubscriptionId("sub_123")
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinaturaPro));

            assertThatThrownBy(() -> billingService.criarCheckout(orgId, "user@test.com", PlanTier.PRO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("já está no plano");
        }
    }

    @Nested
    @DisplayName("cancelarAssinatura")
    class CancelarAssinatura {

        @Test
        @DisplayName("lança exceção quando assinatura não existe")
        void deveLancarExcecaoQuandoAssinaturaNaoExiste() {
            UUID orgId = UUID.randomUUID();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> billingService.cancelarAssinatura(orgId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Assinatura não encontrada");
        }

        @Test
        @DisplayName("lança exceção quando organização já está no plano gratuito")
        void deveLancarExcecaoQuandoJaEhGratuito() {
            UUID orgId = UUID.randomUUID();
            Subscription assinaturaGratuita = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.FREE)
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinaturaGratuita));

            assertThatThrownBy(() -> billingService.cancelarAssinatura(orgId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("plano gratuito");
        }

    }

    @Nested
    @DisplayName("abrirPortal")
    class AbrirPortal {

        @Test
        @DisplayName("lança exceção quando assinatura não existe")
        void deveLancarExcecaoQuandoAssinaturaNaoExiste() {
            UUID orgId = UUID.randomUUID();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> billingService.abrirPortal(orgId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Assinatura não encontrada");
        }

        @Test
        @DisplayName("lança exceção quando não há customer Stripe configurado")
        void deveLancarExcecaoSemStripeCustomer() {
            UUID orgId = UUID.randomUUID();
            Subscription assinatura = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.FREE)
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinatura));

            assertThatThrownBy(() -> billingService.abrirPortal(orgId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("método de pagamento");
        }

        @Test
        @DisplayName("lança exceção SERVICE_UNAVAILABLE quando Stripe não configurado")
        void deveLancarExcecaoQuandoStripeNaoConfigurado() {
            UUID orgId = UUID.randomUUID();
            Subscription assinatura = Subscription.builder()
                    .id(UUID.randomUUID())
                    .organizationId(orgId)
                    .plan(PlanTier.PRO)
                    .stripeCustomerId("cus_123")
                    .build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(assinatura));

            assertThatThrownBy(() -> billingService.abrirPortal(orgId))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Billing não configurado");
        }
    }
}
