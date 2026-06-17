package com.taskflowpro.nfse.application.port.out;

import com.taskflowpro.nfse.domain.entity.NfseEmission;

import java.util.Optional;

public interface NfseEmissionRepositoryPort {
    boolean existsByStripeInvoiceId(String stripeInvoiceId);
    NfseEmission save(NfseEmission emission);
    Optional<NfseEmission> findByStripeInvoiceId(String stripeInvoiceId);
}
