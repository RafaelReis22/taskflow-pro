# NFS-e Integration Notes

## Wiring StripeWebhookController → NfseEventListener

The `StripeWebhookController` must publish a `PaymentSucceededEvent` when Stripe fires
`invoice.payment_succeeded`. The `NfseEventListener` will automatically pick it up.

### What to add in StripeWebhookController:

```java
// Inject in constructor:
private final ApplicationEventPublisher eventPublisher;

// Inside processarPagamentoSucedido() after updating subscription status:
Organization org = organizationRepository.findById(organizationId).orElse(null);
eventPublisher.publishEvent(new PaymentSucceededEvent(
    organizationId,
    invoice.getId(),               // stripeInvoiceId
    invoice.getAmountPaid(),       // amountCents (already in cents)
    org != null ? org.getBillingCpfCnpj() : null,
    org != null ? org.getBillingCompany() : null
));
```

## Environment Variables Required

```
FOCUSNFE_ENABLED=true
FOCUSNFE_TOKEN=<token from focusnfe.com.br>
FOCUSNFE_BASE_URL=https://api.focusnfe.com.br/v2          # production
# FOCUSNFE_BASE_URL=https://homologacao.focusnfe.com.br/v2 # homologation
FOCUSNFE_PRESTADOR_CNPJ=<your company CNPJ, digits only>
FOCUSNFE_PRESTADOR_INSCRICAO_MUNICIPAL=<municipal registration number>
```

## Status Flow

PENDING → EMITTED (success) | ERROR (HTTP error or exception) | SKIPPED (not configured)
