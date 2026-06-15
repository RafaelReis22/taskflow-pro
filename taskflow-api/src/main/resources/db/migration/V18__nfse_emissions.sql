CREATE TABLE nfse_emissions (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    org_id            UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    stripe_invoice_id VARCHAR(255) NOT NULL,
    focus_nfe_id      VARCHAR(255),
    status            VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    amount_cents      INTEGER NOT NULL,
    service_description TEXT NOT NULL DEFAULT 'Serviço de Software como Serviço (SaaS) — TaskFlow Pro',
    cnpj_tomador      VARCHAR(20),
    razao_social      VARCHAR(255),
    municipio_codigo  VARCHAR(10) DEFAULT '3550308',
    nfse_number       VARCHAR(50),
    nfse_pdf_url      TEXT,
    error_message     TEXT,
    emitted_at        TIMESTAMP WITH TIME ZONE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_nfse_org ON nfse_emissions(org_id);
CREATE INDEX idx_nfse_stripe ON nfse_emissions(stripe_invoice_id);
CREATE INDEX idx_nfse_status ON nfse_emissions(status);
