-- SSO Configuration per organization (SAML / OIDC)
CREATE TYPE sso_protocol AS ENUM ('SAML', 'OIDC');

CREATE TABLE sso_configs (
    id              UUID         NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
    organization_id UUID         NOT NULL UNIQUE REFERENCES organizations(id) ON DELETE CASCADE,
    protocol        sso_protocol NOT NULL DEFAULT 'OIDC',
    enabled         BOOLEAN      NOT NULL DEFAULT false,
    -- OIDC fields
    client_id       TEXT,
    client_secret   TEXT,
    issuer_url      TEXT,
    -- SAML fields
    idp_metadata_url TEXT,
    idp_entity_id    TEXT,
    idp_sso_url      TEXT,
    sp_entity_id     TEXT,
    -- Attribute mappings (jsonb)
    attribute_mapping JSONB NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
