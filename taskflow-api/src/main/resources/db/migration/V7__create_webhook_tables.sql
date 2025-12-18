-- Módulo de Webhooks: tabelas webhooks e webhook_deliveries
-- Os tipos webhook_status e webhook_delivery_status já foram criados em V1

CREATE TABLE webhooks (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id  UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    project_id       UUID REFERENCES projects(id) ON DELETE CASCADE,
    name             VARCHAR(255) NOT NULL,
    url              TEXT NOT NULL,
    secret           TEXT NOT NULL,
    status           webhook_status NOT NULL DEFAULT 'ACTIVE',
    events           TEXT NOT NULL,
    created_by       UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE webhook_deliveries (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    webhook_id        UUID NOT NULL REFERENCES webhooks(id) ON DELETE CASCADE,
    event_type        VARCHAR(100) NOT NULL,
    payload           TEXT NOT NULL,
    status            webhook_delivery_status NOT NULL DEFAULT 'PENDING',
    response_code     INTEGER,
    response_body     TEXT,
    attempts          INTEGER NOT NULL DEFAULT 0,
    last_attempt_at   TIMESTAMP WITH TIME ZONE,
    delivered_at      TIMESTAMP WITH TIME ZONE,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_webhooks_org         ON webhooks(organization_id) WHERE status = 'ACTIVE';
CREATE INDEX idx_webhooks_project     ON webhooks(project_id) WHERE project_id IS NOT NULL AND status = 'ACTIVE';
CREATE INDEX idx_deliveries_webhook   ON webhook_deliveries(webhook_id, created_at DESC);
CREATE INDEX idx_deliveries_status    ON webhook_deliveries(status) WHERE status IN ('PENDING', 'RETRYING');
