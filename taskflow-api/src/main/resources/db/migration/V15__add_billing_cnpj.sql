-- Dados fiscais brasileiros para faturamento B2B
ALTER TABLE organizations
    ADD COLUMN IF NOT EXISTS billing_email    VARCHAR(255),
    ADD COLUMN IF NOT EXISTS billing_name     VARCHAR(255),
    ADD COLUMN IF NOT EXISTS cnpj             VARCHAR(18),
    ADD COLUMN IF NOT EXISTS ie               VARCHAR(30),
    ADD COLUMN IF NOT EXISTS billing_address  JSONB NOT NULL DEFAULT '{}';
