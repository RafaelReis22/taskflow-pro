package com.taskflowpro.nfse.infrastructure.persistence;

import com.taskflowpro.nfse.domain.entity.NfseEmission;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NfseEmissionJpaRepository extends JpaRepository<NfseEmission, UUID> {
    Optional<NfseEmission> findByStripeInvoiceId(String stripeInvoiceId);
    boolean existsByStripeInvoiceId(String stripeInvoiceId);
}
