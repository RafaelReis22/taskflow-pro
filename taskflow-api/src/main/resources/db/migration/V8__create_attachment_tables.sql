-- Módulo de Anexos: tabela attachments
-- O tipo attachment_entity já foi criado em V1

CREATE TABLE attachments (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type      attachment_entity NOT NULL,
    entity_id        UUID NOT NULL,
    organization_id  UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    original_name    VARCHAR(500) NOT NULL,
    storage_key      TEXT NOT NULL UNIQUE,
    mime_type        VARCHAR(255) NOT NULL,
    size_bytes       BIGINT NOT NULL,
    uploaded_by      UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    deleted_at       TIMESTAMP WITH TIME ZONE,
    deleted_by       UUID REFERENCES users(id),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_attachments_entity     ON attachments(entity_type, entity_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_attachments_org        ON attachments(organization_id)         WHERE deleted_at IS NULL;
CREATE INDEX idx_attachments_uploader   ON attachments(uploaded_by);
