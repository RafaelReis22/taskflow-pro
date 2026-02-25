-- Módulo de Exportações: tabela exports
-- Os tipos export_format e export_status foram criados em V1

CREATE TABLE exports (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    project_id      UUID REFERENCES projects(id) ON DELETE SET NULL,
    requested_by    UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    format          export_format NOT NULL,
    status          export_status NOT NULL DEFAULT 'PENDING',
    storage_key     TEXT,
    file_name       VARCHAR(500),
    error_message   TEXT,
    row_count       INTEGER,
    started_at      TIMESTAMP WITH TIME ZONE,
    completed_at    TIMESTAMP WITH TIME ZONE,
    expires_at      TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_exports_org_user   ON exports(organization_id, requested_by);
CREATE INDEX idx_exports_status     ON exports(status) WHERE status IN ('PENDING', 'PROCESSING');
CREATE INDEX idx_exports_expires_at ON exports(expires_at) WHERE status = 'DONE';
