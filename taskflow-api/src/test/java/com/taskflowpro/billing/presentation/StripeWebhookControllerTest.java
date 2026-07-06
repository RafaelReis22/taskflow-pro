package com.taskflowpro.billing.presentation;

import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.Invoice;
import com.stripe.model.LineItem;
import com.stripe.model.LineItemCollection;
import com.stripe.model.Price;
import com.stripe.model.checkout.Session;
import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("StripeWebhookController")
class StripeWebhookControllerTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    @Mock
    private OrganizationRepositoryPort organizationRepository;

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private EmailServicePort emailService;

    @Mock
    private Event event;

    @Mock
    private EventDataObjectDeserializer deserializer;

    private StripeWebhookController controller;

    @BeforeEach
    void setUp() {
        controller = new StripeWebhookController(
            subscriptionRepository, organizationRepository, userRepository, emailService);
        ReflectionTestUtils.setField(controller, "priceIdPro", "price_pro_123");
        ReflectionTestUtils.setField(controller, "stripeApiKey", "sk_test_123");
        ReflectionTestUtils.setField(controller, "frontendUrl", "https://app.taskflowpro.com");
        lenient().when(event.getDataObjectDeserializer()).thenReturn(deserializer);
    }

    @SuppressWarnings("unchecked")
    private <T> T invoke(String methodName, Object... args) throws Exception {
        Method method = StripeWebhookController.class.getDeclaredMethod(methodName, Event.class);
        method.setAccessible(true);
        return (T) method.invoke(controller, args);
    }

    private Organization orgWithOwner(UUID orgId, UUID ownerId) {
        return Organization.builder().id(orgId).name("Org Teste").ownerId(ownerId)
            .maxMembers(5).maxProjects(3).build();
    }

    private User owner(UUID ownerId) {
        return User.builder().id(ownerId).email("owner@test.com").firstName("Owner").build();
    }

    @Nested
    @DisplayName("handle")
    class Handle {

        @Test
        @DisplayName("retorna 200 sem processar quando webhook-secret não está configurado")
        void deveRetornar200QuandoSecretNaoConfigurado() {
            ReflectionTestUtils.setField(controller, "webhookSecret", "");

            ResponseEntity<Void> response = controller.handle("{}", "assinatura-qualquer");

            assertThat(response.getStatusCode().value()).isEqualTo(200);
        }

        @Test
        @DisplayName("retorna 400 quando a assinatura do webhook é inválida")
        void deveRetornar400QuandoAssinaturaInvalida() {
            ReflectionTestUtils.setField(controller, "webhookSecret", "whsec_test");

            ResponseEntity<Void> response = controller.handle("{\"type\":\"x\"}", "assinatura-invalida");

            assertThat(response.getStatusCode().value()).isEqualTo(400);
        }
    }

    @Nested
    @DisplayName("processarCheckoutConcluido")
    class ProcessarCheckoutConcluido {

        @Test
        @DisplayName("ativa plano PRO e notifica owner quando price corresponde ao priceIdPro")
        void deveAtivarPlanoProEnotificarOwner() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Session session = mockSessionWithLineItems(orgId, "price_pro_123");

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.FREE).status(SubscriptionStatus.ACTIVE).build();
            when(deserializer.getObject()).thenReturn(Optional.of(session));
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository).save(argThatPlanIs(PlanTier.PRO));
            verify(emailService).sendSubscriptionActivated("owner@test.com", "Owner", "PRO");
            verify(organizationRepository).save(any());
        }

        @Test
        @DisplayName("ativa plano BUSINESS quando price não corresponde ao priceIdPro")
        void deveAtivarPlanoBusinessQuandoPriceDiferente() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Session session = mockSessionWithLineItems(orgId, "price_business_999");

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.FREE).status(SubscriptionStatus.ACTIVE).build();
            when(deserializer.getObject()).thenReturn(Optional.of(session));
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository).save(argThatPlanIs(PlanTier.BUSINESS));
        }

        @Test
        @DisplayName("não faz nada quando metadata não contém organizationId")
        void naoDeveFazerNadaSemOrganizationId() throws Exception {
            Session session = mock(Session.class);
            when(session.getMetadata()).thenReturn(Map.of());
            when(deserializer.getObject()).thenReturn(Optional.of(session));

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository, never()).save(any());
        }

        @Test
        @DisplayName("não ativa plano quando não é possível resolver o price (falha de rede)")
        void naoDeveAtivarPlanoQuandoResolverPriceFalha() throws Exception {
            UUID orgId = UUID.randomUUID();
            Session session = mock(Session.class);
            when(session.getMetadata()).thenReturn(Map.of("organizationId", orgId.toString()));
            when(session.getId()).thenReturn("cs_test_1");
            when(session.listLineItems(anyMap(), any())).thenThrow(
                new ApiConnectionException("sem rede"));
            when(deserializer.getObject()).thenReturn(Optional.of(session));

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository, never()).save(any());
        }

        @Test
        @DisplayName("não ativa plano quando não há line items na sessão")
        void naoDeveAtivarPlanoSemLineItems() throws Exception {
            UUID orgId = UUID.randomUUID();
            Session session = mock(Session.class);
            when(session.getMetadata()).thenReturn(Map.of("organizationId", orgId.toString()));
            LineItemCollection lineItems = mock(LineItemCollection.class);
            when(lineItems.getData()).thenReturn(List.of());
            when(session.listLineItems(anyMap(), any())).thenReturn(lineItems);
            when(deserializer.getObject()).thenReturn(Optional.of(session));

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository, never()).save(any());
        }

        @Test
        @DisplayName("não faz nada quando a assinatura correspondente não existe")
        void naoDeveFazerNadaQuandoAssinaturaNaoExiste() throws Exception {
            UUID orgId = UUID.randomUUID();
            Session session = mockSessionWithLineItems(orgId, "price_pro_123");
            when(deserializer.getObject()).thenReturn(Optional.of(session));
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            invoke("processarCheckoutConcluido", event);

            verify(subscriptionRepository, never()).save(any());
        }

        private Session mockSessionWithLineItems(UUID orgId, String priceId) {
            Session session = org.mockito.Mockito.mock(Session.class);
            when(session.getMetadata()).thenReturn(Map.of("organizationId", orgId.toString()));
            lenient().when(session.getId()).thenReturn("cs_test_1");
            lenient().when(session.getCustomer()).thenReturn("cus_123");
            lenient().when(session.getSubscription()).thenReturn("sub_123");
            Price price = org.mockito.Mockito.mock(Price.class);
            when(price.getId()).thenReturn(priceId);
            LineItem lineItem = org.mockito.Mockito.mock(LineItem.class);
            when(lineItem.getPrice()).thenReturn(price);
            LineItemCollection lineItems = org.mockito.Mockito.mock(LineItemCollection.class);
            when(lineItems.getData()).thenReturn(List.of(lineItem));
            try {
                when(session.listLineItems(anyMap(), any())).thenReturn(lineItems);
            } catch (StripeException e) {
                throw new RuntimeException(e);
            }
            return session;
        }

        private Subscription argThatPlanIs(PlanTier plan) {
            return org.mockito.ArgumentMatchers.argThat(s -> s.getPlan() == plan);
        }
    }

    @Nested
    @DisplayName("processarSubscriptionAtualizada")
    class ProcessarSubscriptionAtualizada {

        @Test
        @DisplayName("atualiza o status da assinatura existente")
        void deveAtualizarStatusDaAssinatura() throws Exception {
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_abc");
            when(stripeSub.getStatus()).thenReturn("past_due");
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(UUID.randomUUID()).plan(PlanTier.PRO)
                .status(SubscriptionStatus.ACTIVE).stripeSubscriptionId("sub_abc").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_abc")).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            invoke("processarSubscriptionAtualizada", event);

            verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                s -> s.getStatus() == SubscriptionStatus.PAST_DUE && s.getPlan() == PlanTier.PRO));
        }

        @Test
        @DisplayName("não faz nada quando a assinatura stripe é desconhecida")
        void naoDeveFazerNadaQuandoDesconhecida() throws Exception {
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_unknown");
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));
            when(subscriptionRepository.findByStripeSubscriptionId("sub_unknown")).thenReturn(Optional.empty());

            invoke("processarSubscriptionAtualizada", event);

            verify(subscriptionRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("processarSubscriptionCancelada")
    class ProcessarSubscriptionCancelada {

        @Test
        @DisplayName("rebaixa a organização para FREE e notifica owner")
        void deveRebaixarParaFreeENotificar() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_cancel");
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.BUSINESS)
                .status(SubscriptionStatus.ACTIVE).stripeSubscriptionId("sub_cancel").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_cancel")).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarSubscriptionCancelada", event);

            verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                s -> s.getPlan() == PlanTier.FREE && s.getStatus() == SubscriptionStatus.CANCELED));
            verify(emailService).sendSubscriptionCanceled("owner@test.com", "Owner", "Org Teste");
        }

        @Test
        @DisplayName("não faz nada quando a assinatura stripe é desconhecida")
        void naoDeveFazerNadaQuandoDesconhecida() throws Exception {
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_unknown");
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));
            when(subscriptionRepository.findByStripeSubscriptionId("sub_unknown")).thenReturn(Optional.empty());

            invoke("processarSubscriptionCancelada", event);

            verify(subscriptionRepository, never()).save(any());
            verify(emailService, never()).sendSubscriptionCanceled(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("processarPagamentoFalhou")
    class ProcessarPagamentoFalhou {

        @Test
        @DisplayName("marca assinatura como PAST_DUE e notifica owner")
        void deveMarcarComoPastDue() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Invoice invoice = org.mockito.Mockito.mock(Invoice.class);
            when(invoice.getSubscription()).thenReturn("sub_fail");
            when(deserializer.getObject()).thenReturn(Optional.of(invoice));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.PRO)
                .status(SubscriptionStatus.ACTIVE).stripeSubscriptionId("sub_fail").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_fail")).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarPagamentoFalhou", event);

            verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                s -> s.getStatus() == SubscriptionStatus.PAST_DUE));
            verify(emailService).sendPaymentFailed(
                "owner@test.com", "Owner", "https://app.taskflowpro.com/dashboard/billing");
        }

        @Test
        @DisplayName("não faz nada quando a assinatura stripe é desconhecida")
        void naoDeveFazerNadaQuandoDesconhecida() throws Exception {
            Invoice invoice = org.mockito.Mockito.mock(Invoice.class);
            when(invoice.getSubscription()).thenReturn("sub_unknown");
            when(deserializer.getObject()).thenReturn(Optional.of(invoice));
            when(subscriptionRepository.findByStripeSubscriptionId("sub_unknown")).thenReturn(Optional.empty());

            invoke("processarPagamentoFalhou", event);

            verify(subscriptionRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("processarPagamentoSucedido")
    class ProcessarPagamentoSucedido {

        @Test
        @DisplayName("reativa assinatura quando estava PAST_DUE")
        void deveReativarAssinaturaPastDue() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            Invoice invoice = org.mockito.Mockito.mock(Invoice.class);
            when(invoice.getSubscription()).thenReturn("sub_ok");
            when(deserializer.getObject()).thenReturn(Optional.of(invoice));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.PRO)
                .status(SubscriptionStatus.PAST_DUE).stripeSubscriptionId("sub_ok").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_ok")).thenReturn(Optional.of(existente));
            when(subscriptionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarPagamentoSucedido", event);

            verify(subscriptionRepository).save(org.mockito.ArgumentMatchers.argThat(
                s -> s.getStatus() == SubscriptionStatus.ACTIVE));
            verify(emailService).sendSubscriptionActivated("owner@test.com", "Owner", "PRO");
        }

        @Test
        @DisplayName("não faz nada quando a assinatura já estava ativa")
        void naoDeveFazerNadaQuandoJaAtiva() throws Exception {
            Invoice invoice = org.mockito.Mockito.mock(Invoice.class);
            when(invoice.getSubscription()).thenReturn("sub_active");
            when(deserializer.getObject()).thenReturn(Optional.of(invoice));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(UUID.randomUUID()).plan(PlanTier.PRO)
                .status(SubscriptionStatus.ACTIVE).stripeSubscriptionId("sub_active").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_active")).thenReturn(Optional.of(existente));

            invoke("processarPagamentoSucedido", event);

            verify(subscriptionRepository, never()).save(any());
        }

        @Test
        @DisplayName("não faz nada quando a invoice não está associada a uma assinatura")
        void naoDeveFazerNadaSemAssinaturaAssociada() throws Exception {
            Invoice invoice = org.mockito.Mockito.mock(Invoice.class);
            when(invoice.getSubscription()).thenReturn(null);
            when(deserializer.getObject()).thenReturn(Optional.of(invoice));

            invoke("processarPagamentoSucedido", event);

            verify(subscriptionRepository, never()).findByStripeSubscriptionId(any());
        }
    }

    @Nested
    @DisplayName("processarTrialExpirando")
    class ProcessarTrialExpirando {

        @Test
        @DisplayName("notifica owner com os dias restantes calculados a partir do trialEnd")
        void deveNotificarComDiasRestantes() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            long trialEndEpoch = Instant.now().plusSeconds(3 * 86400 + 3600).getEpochSecond();
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_trial");
            when(stripeSub.getTrialEnd()).thenReturn(trialEndEpoch);
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.PRO)
                .status(SubscriptionStatus.TRIALING).stripeSubscriptionId("sub_trial").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_trial")).thenReturn(Optional.of(existente));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarTrialExpirando", event);

            verify(emailService).sendTrialWillEnd(
                "owner@test.com", "Owner", 3, "https://app.taskflowpro.com/dashboard/billing");
        }

        @Test
        @DisplayName("usa 3 dias como padrão quando trialEnd é nulo")
        void deveUsarPadraoQuandoTrialEndNulo() throws Exception {
            UUID orgId = UUID.randomUUID();
            UUID ownerId = UUID.randomUUID();
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_trial2");
            when(stripeSub.getTrialEnd()).thenReturn(null);
            when(deserializer.getObject()).thenReturn(Optional.of(stripeSub));

            Subscription existente = Subscription.builder().id(UUID.randomUUID())
                .organizationId(orgId).plan(PlanTier.PRO)
                .status(SubscriptionStatus.TRIALING).stripeSubscriptionId("sub_trial2").build();
            when(subscriptionRepository.findByStripeSubscriptionId("sub_trial2")).thenReturn(Optional.of(existente));
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(orgWithOwner(orgId, ownerId)));
            when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner(ownerId)));

            invoke("processarTrialExpirando", event);

            verify(emailService).sendTrialWillEnd(
                "owner@test.com", "Owner", 3, "https://app.taskflowpro.com/dashboard/billing");
        }
    }

    @Nested
    @DisplayName("resolverObjeto")
    class ResolverObjeto {

        @Test
        @DisplayName("usa deserializeUnsafe quando getObject() retorna vazio (mismatch de versão de API)")
        void deveUsarFallbackDeserializeUnsafe() throws Exception {
            com.stripe.model.Subscription stripeSub = org.mockito.Mockito.mock(com.stripe.model.Subscription.class);
            when(stripeSub.getId()).thenReturn("sub_fallback");
            when(deserializer.getObject()).thenReturn(Optional.empty());
            when(deserializer.deserializeUnsafe()).thenReturn(stripeSub);
            when(subscriptionRepository.findByStripeSubscriptionId("sub_fallback")).thenReturn(Optional.empty());

            invoke("processarSubscriptionAtualizada", event);

            verify(deserializer).deserializeUnsafe();
        }

        @Test
        @DisplayName("retorna nulo (sem processar) quando deserializeUnsafe falha")
        void deveRetornarNuloQuandoDeserializeUnsafeFalha() throws Exception {
            when(deserializer.getObject()).thenReturn(Optional.empty());
            when(event.getType()).thenReturn("customer.subscription.updated");
            when(deserializer.deserializeUnsafe()).thenThrow(
                new EventDataObjectDeserializationException("erro", "{}"));

            invoke("processarSubscriptionAtualizada", event);

            verify(subscriptionRepository, never()).findByStripeSubscriptionId(any());
        }
    }
}
