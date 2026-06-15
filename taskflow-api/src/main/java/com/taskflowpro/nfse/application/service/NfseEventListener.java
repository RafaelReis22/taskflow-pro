package com.taskflowpro.nfse.application.service;

import com.taskflowpro.billing.domain.event.PaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NfseEventListener {

    private final NfseService nfseService;

    @Async
    @EventListener
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        log.info("Emitindo NFS-e para invoice={} org={}", event.stripeInvoiceId(), event.orgId());
        nfseService.emitirNfse(
            event.orgId(),
            event.stripeInvoiceId(),
            event.amountCents(),
            event.cnpjTomador(),
            event.razaoSocial()
        );
    }
}
