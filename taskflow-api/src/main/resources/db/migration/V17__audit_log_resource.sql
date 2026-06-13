ALTER TABLE audit_logs
    ADD COLUMN IF NOT EXISTS resource_id   UUID,
    ADD COLUMN IF NOT EXISTS resource_type VARCHAR(50);

CREATE INDEX IF NOT EXISTS idx_audit_logs_resource ON audit_logs(resource_id) WHERE resource_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_audit_logs_user_created ON audit_logs(user_id, created_at DESC);
