package com.taskflowpro.nfse.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "nfse_emissions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NfseEmission {

    private static final String DEFAULT_SERVICE_DESC =
        "Serviço de Software como Serviço (SaaS) — TaskFlow Pro";
    private static final String DEFAULT_MUNICIPIO = "3550308";
    private static final String STATUS_PENDING = "PENDING";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "org_id", nullable = false)
    private UUID orgId;

    @Column(name = "stripe_invoice_id", nullable = false)
    private String stripeInvoiceId;

    @Column(name = "focus_nfe_id")
    private String focusNfeId;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "amount_cents", nullable = false)
    private Integer amountCents;

    @Column(name = "service_description", nullable = false)
    private String serviceDescription;

    @Column(name = "cnpj_tomador")
    private String cnpjTomador;

    @Column(name = "razao_social")
    private String razaoSocial;

    @Column(name = "municipio_codigo")
    private String municipioCodigo;

    @Column(name = "nfse_number")
    private String nfseNumber;

    @Column(name = "nfse_pdf_url")
    private String nfsePdfUrl;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "emitted_at")
    private Instant emittedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (status == null) {
            status = STATUS_PENDING;
        }
        if (serviceDescription == null) {
            serviceDescription = DEFAULT_SERVICE_DESC;
        }
        if (municipioCodigo == null) {
            municipioCodigo = DEFAULT_MUNICIPIO;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}
