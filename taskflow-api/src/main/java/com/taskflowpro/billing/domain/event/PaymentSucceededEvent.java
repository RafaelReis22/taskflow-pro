package com.taskflowpro.billing.domain.event;

import java.util.UUID;

public record PaymentSucceededEvent(
    UUID orgId,
    String stripeInvoiceId,
    long amountCents,
    String cnpjTomador,
    String razaoSocial
) {}
