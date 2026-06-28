package com.taskflowpro.billing.application.service;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.taskflowpro.billing.application.dto.response.CheckoutResponse;
import com.taskflowpro.billing.application.dto.response.SubscriptionResponse;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private final SubscriptionRepository subscriptionRepository;

    @Value("${stripe.price-id-pro:}")
    private String priceIdPro;

    @Value("${stripe.price-id-business:}")
    private String priceIdBusiness;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Value("${stripe.api-key:}")
    private String stripeApiKey;

    // PIX precisa ser ativado manualmente em Settings > Payment methods no
    // dashboard da conta Stripe — contas novas (inclusive em modo teste) não
    // vêm com isso ligado, e mandar esse tipo sem ativar quebra o checkout
    // inteiro com "payment method type provided: pix is invalid". Desligado
    // por padrão; ativa via STRIPE_ENABLE_PIX=true depois de habilitar no
    // dashboard.
    @Value("${stripe.enable-pix:false}")
    private boolean enablePix;

    public SubscriptionResponse buscarAssinatura(UUID organizationId) {
        Subscription subscription = subscriptionRepository.findByOrganizationId(organizationId)
                .orElseGet(() -> criarGratuito(organizationId));
        return SubscriptionResponse.from(subscription);
    }

    public CheckoutResponse criarCheckout(UUID organizationId, String userEmail, PlanTier plano) {
        if (plano == PlanTier.FREE) {
            throw new BusinessException("Não é possível fazer checkout para o plano gratuito",
                    HttpStatus.BAD_REQUEST);
        }
        configurarStripe();
        try {
            Subscription assinatura = subscriptionRepository.findByOrganizationId(organizationId)
                    .orElseGet(() -> criarGratuito(organizationId));

            String customerId = resolverOuCriarCustomer(assinatura, userEmail, organizationId);
            String priceId = plano == PlanTier.PRO ? priceIdPro : priceIdBusiness;

            com.stripe.param.checkout.SessionCreateParams.Builder sessionBuilder =
                    com.stripe.param.checkout.SessionCreateParams.builder()
                                    .setMode(com.stripe.param.checkout.SessionCreateParams.Mode.SUBSCRIPTION)
                                    .setCustomer(customerId)
                                    .addPaymentMethodType(
                                            com.stripe.param.checkout.SessionCreateParams.PaymentMethodType.CARD);
            if (enablePix) {
                sessionBuilder.addPaymentMethodType(
                        com.stripe.param.checkout.SessionCreateParams.PaymentMethodType.PIX);
            }

            com.stripe.model.checkout.Session session =
                    com.stripe.model.checkout.Session.create(
                            sessionBuilder
                                    .addLineItem(com.stripe.param.checkout.SessionCreateParams.LineItem.builder()
                                            .setPrice(priceId)
                                            .setQuantity(1L)
                                            .build())
                                    .setSubscriptionData(
                                            com.stripe.param.checkout.SessionCreateParams.SubscriptionData.builder()
                                                    .setTrialPeriodDays(14L)
                                                    .build())
                                    .setSuccessUrl(frontendUrl + "/dashboard/billing?success=true")
                                    .setCancelUrl(frontendUrl + "/dashboard/billing?canceled=true")
                                    .putMetadata("organizationId", organizationId.toString())
                                    .build());

            return new CheckoutResponse(session.getUrl());
        } catch (StripeException e) {
            log.error("Erro ao criar checkout Stripe para org={}: {}", organizationId, e.getMessage());
            throw new BusinessException("Erro ao criar sessão de pagamento", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public CheckoutResponse abrirPortal(UUID organizationId) {
        Subscription assinatura = subscriptionRepository.findByOrganizationId(organizationId)
                .orElseThrow(() -> new BusinessException("Assinatura não encontrada", HttpStatus.NOT_FOUND));
        if (assinatura.getStripeCustomerId() == null) {
            throw new BusinessException("Nenhum método de pagamento configurado", HttpStatus.BAD_REQUEST);
        }
        configurarStripe();
        try {
            com.stripe.model.billingportal.Session portalSession =
                    com.stripe.model.billingportal.Session.create(
                            com.stripe.param.billingportal.SessionCreateParams.builder()
                                    .setCustomer(assinatura.getStripeCustomerId())
                                    .setReturnUrl(frontendUrl + "/dashboard/billing")
                                    .build());
            return new CheckoutResponse(portalSession.getUrl());
        } catch (StripeException e) {
            log.error("Erro ao abrir portal Stripe para org={}: {}", organizationId, e.getMessage());
            throw new BusinessException("Erro ao abrir portal de cobrança", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private Subscription criarGratuito(UUID organizationId) {
        return subscriptionRepository.save(Subscription.builder()
                .organizationId(organizationId)
                .plan(PlanTier.FREE)
                .build());
    }

    private String resolverOuCriarCustomer(Subscription assinatura, String email, UUID organizationId)
            throws StripeException {
        if (assinatura.getStripeCustomerId() != null) {
            return assinatura.getStripeCustomerId();
        }
        Customer customer = Customer.create(
                com.stripe.param.CustomerCreateParams.builder()
                        .setEmail(email)
                        .putMetadata("organizationId", organizationId.toString())
                        .build());
        subscriptionRepository.save(assinatura.withStripeData(
                customer.getId(), null, null, null));
        return customer.getId();
    }

    private void configurarStripe() {
        if (stripeApiKey.isBlank()) {
            throw new BusinessException("Billing não configurado neste ambiente",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        Stripe.apiKey = stripeApiKey;
    }
}
