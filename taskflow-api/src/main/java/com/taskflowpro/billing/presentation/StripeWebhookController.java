package com.taskflowpro.billing.presentation;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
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

        switch (event.getType()) {
            case "checkout.session.completed" -> processarCheckoutConcluido(event);
            case "customer.subscription.updated" -> processarSubscriptionAtualizada(event);
            case "customer.subscription.deleted" -> processarSubscriptionCancelada(event);
            case "invoice.payment_failed" -> processarPagamentoFalhou(event);
            case "invoice.payment_succeeded" -> processarPagamentoSucedido(event);
            case "customer.subscription.trial_will_end" -> processarTrialExpirando(event);
            default -> log.debug("Evento Stripe ignorado: {}", event.getType());
        }

        return ResponseEntity.ok().build();
    }

    private void processarCheckoutConcluido(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
            Session session = (Session) obj;
            String orgId = session.getMetadata().get("organizationId");
            if (orgId == null) {
                return;
            }

            UUID organizationId = UUID.fromString(orgId);
            String priceId = session.getLineItems() != null && !session.getLineItems().getData().isEmpty()
                    ? session.getLineItems().getData().get(0).getPrice().getId()
                    : "";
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
        });
    }

    private void processarSubscriptionAtualizada(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
            com.stripe.model.Subscription sub = (com.stripe.model.Subscription) obj;
            subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresent(assinatura -> {
                PlanTier planAnterior = assinatura.getPlan();
                SubscriptionStatus status = mapearStatus(sub.getStatus());
                subscriptionRepository.save(assinatura.withPlan(assinatura.getPlan(), status));
                log.info("Assinatura atualizada: stripeId={}, status={}", sub.getId(), status);
            });
        });
    }

    private void processarSubscriptionCancelada(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
            com.stripe.model.Subscription sub = (com.stripe.model.Subscription) obj;
            subscriptionRepository.findByStripeSubscriptionId(sub.getId()).ifPresent(assinatura -> {
                UUID orgId = assinatura.getOrganizationId();
                subscriptionRepository.save(assinatura.withPlan(PlanTier.FREE, SubscriptionStatus.CANCELED));
                atualizarLimitesOrganizacao(orgId, PlanTier.FREE);
                notificarOwner(orgId, (owner, orgName) ->
                    emailService.sendSubscriptionCanceled(owner.getEmail(), owner.getFirstName(), orgName));
                log.info("Assinatura cancelada — org rebaixada para FREE: stripeId={}", sub.getId());
            });
        });
    }

    private void processarPagamentoFalhou(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
            com.stripe.model.Invoice invoice = (com.stripe.model.Invoice) obj;
            subscriptionRepository.findByStripeSubscriptionId(invoice.getSubscription())
                    .ifPresent(assinatura -> {
                        UUID orgId = assinatura.getOrganizationId();
                        subscriptionRepository.save(
                                assinatura.withPlan(assinatura.getPlan(), SubscriptionStatus.PAST_DUE));
                        notificarOwner(orgId, (owner, orgName) ->
                            emailService.sendPaymentFailed(owner.getEmail(), owner.getFirstName(),
                                frontendUrl + "/dashboard/billing"));
                        log.warn("Pagamento falhou: org={}", orgId);
                    });
        });
    }

    private void processarPagamentoSucedido(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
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
        });
    }

    private void processarTrialExpirando(Event event) {
        event.getDataObjectDeserializer().getObject().ifPresent(obj -> {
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
        });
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
