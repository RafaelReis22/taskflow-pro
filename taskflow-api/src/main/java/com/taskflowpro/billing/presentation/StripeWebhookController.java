package com.taskflowpro.billing.presentation;

import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.EventDataObjectDeserializer;
import com.stripe.model.LineItemCollection;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/billing/webhook")
@RequiredArgsConstructor
public class StripeWebhookController {

    private final SubscriptionRepository subscriptionRepository;
    private final OrganizationRepositoryPort organizationRepository;
    private final UserRepositoryPort userRepository;
    private final EmailServicePort emailService;

    @Value("${stripe.webhook-secret:}")
    private String webhookSecret;

    @Value("${stripe.price-id-pro:}")
    private String priceIdPro;

    @Value("${stripe.api-key:}")
    private String stripeApiKey;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @PostMapping
    public ResponseEntity<Void> handle(
            @RequestBody String payload,
            @RequestHeader("Stripe-Signature") String signature) {

        if (webhookSecret.isBlank()) {
            log.warn("Webhook Stripe recebido mas webhook-secret não está configurado");
            return ResponseEntity.ok().build();
        }

        Event event;
        try {
            event = Webhook.constructEvent(payload, signature, webhookSecret);
        } catch (SignatureVerificationException e) {
            log.warn("Assinatura inválida no webhook Stripe: {}", e.getMessage());
            return ResponseEntity.status(400).build();
        }

        log.debug("Webhook Stripe recebido: type={}", event.getType());

        // Antes, uma exceção em qualquer processarXxx() nunca chegava até
        // aqui de um jeito visível — não tinha catch nenhum, mas também não
        // tinha nada capturando/alertando; dependia 100% do Stripe logar
        // como falha nos dashboards deles. Agora loga com contexto e
        // devolve 500 de propósito: o Stripe reenviar automaticamente
        // (retry deles) e o Sentry captura a exceção de verdade.
        try {
            switch (event.getType()) {
                case "checkout.session.completed" -> processarCheckoutConcluido(event);
                case "customer.subscription.updated" -> processarSubscriptionAtualizada(event);
                case "customer.subscription.deleted" -> processarSubscriptionCancelada(event);
                case "invoice.payment_failed" -> processarPagamentoFalhou(event);
                case "invoice.payment_succeeded" -> processarPagamentoSucedido(event);
                case "customer.subscription.trial_will_end" -> processarTrialExpirando(event);
                default -> log.debug("Evento Stripe ignorado: {}", event.getType());
            }
        } catch (RuntimeException e) {
            log.error("Falha ao processar webhook Stripe: type={}, eventId={}",
                event.getType(), event.getId(), e);
            return ResponseEntity.status(500).build();
        }

        return ResponseEntity.ok().build();
    }

    // event.getDataObjectDeserializer().getObject() volta Optional.empty()
    // silenciosamente (sem exception, sem log) quando a versão da API
    // configurada na conta Stripe (aqui, 2023-10-16) não bate com a versão
    // que o SDK stripe-java foi compilado para entender (28.3.0 é muito mais
    // recente) — o webhook processava com 200 OK mas nunca atualizava nada.
    // deserializeUnsafe() ignora esse pin de versão e resolve pela classe de
    // modelo atual do SDK, que é o fallback recomendado pela própria Stripe.
    private StripeObject resolverObjeto(Event event) {
        EventDataObjectDeserializer deserializer = event.getDataObjectDeserializer();
        return deserializer.getObject().orElseGet(() -> {
            try {
                return deserializer.deserializeUnsafe();
            } catch (EventDataObjectDeserializationException e) {
                log.warn("Falha ao desserializar payload do webhook Stripe: type={}, erro={}",
                        event.getType(), e.getMessage());
                return null;
            }
        });
    }

    // O payload do webhook checkout.session.completed nunca vem com
    // line_items preenchido (session.getLineItems() é sempre null aqui,
    // mesmo com o objeto corretamente desserializado) — line items só vêm
    // expandidos numa resposta de API direta. Sem isso, o price nunca batia
    // com priceIdPro e todo checkout Pro era silenciosamente ativado como
    // Business.
    //
    // A api key é passada via RequestOptions por chamada (não via campo
    // estático Stripe.apiKey) para não mutar estado global compartilhado
    // entre threads/requests concorrentes.
    private String resolverPriceId(Session session) {
        try {
            RequestOptions options = RequestOptions.builder()
                    .setApiKey(stripeApiKey)
                    .build();
            LineItemCollection lineItems = session.listLineItems(Collections.emptyMap(), options);
            if (lineItems.getData().isEmpty()) {
                return null;
            }
            return lineItems.getData().get(0).getPrice().getId();
        } catch (StripeException e) {
            log.error("Falha ao buscar line items da sessão de checkout {}: {}", session.getId(), e.getMessage());
            return null;
        }
    }

    private void processarCheckoutConcluido(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            Session session = (Session) obj;
            String orgId = session.getMetadata().get("organizationId");
            if (orgId == null) {
                return;
            }

            UUID organizationId = UUID.fromString(orgId);
            String priceId = resolverPriceId(session);
            // Se o price não bater com nenhum plano pago conhecido, não dá
            // pra assumir Business por eliminação — isso ativaria o plano
            // mais caro por engano sempre que a resolução do price falhar.
            if (priceId == null) {
                log.error("Checkout concluído sem price_id resolvível: org={}, session={}", orgId, session.getId());
                return;
            }
            PlanTier plano = priceId.equals(priceIdPro) ? PlanTier.PRO : PlanTier.BUSINESS;

            subscriptionRepository.findByOrganizationId(organizationId).ifPresent(assinatura -> {
                subscriptionRepository.save(assinatura.withStripeData(
                        session.getCustomer(),
                        session.getSubscription(),
                        Instant.now(),
                        null).withPlan(plano, SubscriptionStatus.ACTIVE));
                atualizarLimitesOrganizacao(organizationId, plano);
                notificarOwner(organizationId, (owner, orgName) ->
                    emailService.sendSubscriptionActivated(owner.getEmail(), owner.getFirstName(), plano.name()));
            });
            log.info("Checkout concluído: org={}, plano={}", orgId, plano);
        }
    }

    private void processarSubscriptionAtualizada(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            com.stripe.model.Subscription sub = (com.stripe.model.Subscription) obj;
            subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresentOrElse(assinatura -> {
                SubscriptionStatus status = mapearStatus(sub.getStatus());
                subscriptionRepository.save(assinatura.withPlan(assinatura.getPlan(), status));
                log.info("Assinatura atualizada: stripeId={}, status={}", sub.getId(), status);
            }, () -> log.warn(
                "Webhook customer.subscription.updated para assinatura desconhecida: stripeId={}", sub.getId()));
        }
    }

    private void processarSubscriptionCancelada(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            com.stripe.model.Subscription sub = (com.stripe.model.Subscription) obj;
            subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresentOrElse(assinatura -> {
                UUID orgId = assinatura.getOrganizationId();
                subscriptionRepository.save(assinatura.withPlan(PlanTier.FREE, SubscriptionStatus.CANCELED));
                atualizarLimitesOrganizacao(orgId, PlanTier.FREE);
                notificarOwner(orgId, (owner, orgName) ->
                    emailService.sendSubscriptionCanceled(owner.getEmail(), owner.getFirstName(), orgName));
                log.info("Assinatura cancelada — org rebaixada para FREE: stripeId={}", sub.getId());
            }, () -> log.warn(
                "Webhook customer.subscription.deleted para assinatura desconhecida: stripeId={}", sub.getId()));
        }
    }

    private void processarPagamentoFalhou(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            com.stripe.model.Invoice invoice = (com.stripe.model.Invoice) obj;
            subscriptionRepository.findByStripeSubscriptionId(invoice.getSubscription())
                    .ifPresentOrElse(assinatura -> {
                        UUID orgId = assinatura.getOrganizationId();
                        subscriptionRepository.save(
                                assinatura.withPlan(assinatura.getPlan(), SubscriptionStatus.PAST_DUE));
                        notificarOwner(orgId, (owner, orgName) ->
                            emailService.sendPaymentFailed(owner.getEmail(), owner.getFirstName(),
                                frontendUrl + "/dashboard/billing"));
                        log.warn("Pagamento falhou: org={}", orgId);
                    }, () -> log.warn("Webhook invoice.payment_failed para assinatura desconhecida: stripeSubId={}",
                        invoice.getSubscription()));
        }
    }

    private void processarPagamentoSucedido(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            com.stripe.model.Invoice invoice = (com.stripe.model.Invoice) obj;
            if (invoice.getSubscription() == null) {
                return;
            }
            subscriptionRepository.findByStripeSubscriptionId(invoice.getSubscription())
                    .ifPresent(assinatura -> {
                        if (assinatura.getStatus() == SubscriptionStatus.PAST_DUE) {
                            subscriptionRepository.save(
                                assinatura.withPlan(assinatura.getPlan(), SubscriptionStatus.ACTIVE));
                            notificarOwner(assinatura.getOrganizationId(), (owner, orgName) ->
                                emailService.sendSubscriptionActivated(owner.getEmail(), owner.getFirstName(),
                                    assinatura.getPlan().name()));
                        }
                    });
        }
    }

    private void processarTrialExpirando(Event event) {
        StripeObject obj = resolverObjeto(event);
        if (obj != null) {
            com.stripe.model.Subscription sub = (com.stripe.model.Subscription) obj;
            subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresent(assinatura -> {
                long daysLeft = sub.getTrialEnd() != null
                    ? ChronoUnit.DAYS.between(Instant.now(), Instant.ofEpochSecond(sub.getTrialEnd()))
                    : 3L;
                notificarOwner(assinatura.getOrganizationId(), (owner, orgName) ->
                    emailService.sendTrialWillEnd(owner.getEmail(), owner.getFirstName(),
                        (int) daysLeft, frontendUrl + "/dashboard/billing"));
                log.info("Trial expirando em {} dias: stripeId={}", daysLeft, sub.getId());
            });
        }
    }

    private void notificarOwner(UUID organizationId, OwnerNotifier notifier) {
        organizationRepository.findById(organizationId).ifPresent(org ->
            userRepository.findById(org.getOwnerId()).ifPresent(owner ->
                notifier.notify(owner, org.getName())));
    }

    private void atualizarLimitesOrganizacao(UUID organizationId, PlanTier plano) {
        organizationRepository.findById(organizationId).ifPresent(org -> {
            org.setMaxMembers(plano.getMaxMembers());
            org.setMaxProjects(plano.getMaxProjects());
            organizationRepository.save(org);
        });
    }

    private SubscriptionStatus mapearStatus(String stripeStatus) {
        return switch (stripeStatus) {
            case "active" -> SubscriptionStatus.ACTIVE;
            case "trialing" -> SubscriptionStatus.TRIALING;
            case "past_due" -> SubscriptionStatus.PAST_DUE;
            case "canceled" -> SubscriptionStatus.CANCELED;
            default -> SubscriptionStatus.INCOMPLETE;
        };
    }

    @FunctionalInterface
    private interface OwnerNotifier {
        void notify(com.taskflowpro.user.domain.entity.User owner, String orgName);
    }
}
