-- V3: Organizations, members, and invitations

-- ==================== ORGANIZATIONS ====================

CREATE TABLE organizations (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255) NOT NULL,
    slug            VARCHAR(100) NOT NULL,
    plan            organization_plan NOT NULL DEFAULT 'FREE',
    owner_id        UUID NOT NULL REFERENCES users(id),
    logo_url        VARCHAR(500),
    website         VARCHAR(255),
    settings        JSONB NOT NULL DEFAULT '{}',        -- feature flags, preferences
    max_members     INTEGER NOT NULL DEFAULT 5,
    max_projects    INTEGER NOT NULL DEFAULT 3,
    deleted_at      TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    created_by      UUID REFERENCES users(id),
    updated_by      UUID REFERENCES users(id)
);

CREATE UNIQUE INDEX idx_organizations_slug ON organizations(slug)
    WHERE deleted_at IS NULL;
CREATE INDEX idx_organizations_owner_id ON organizations(owner_id);
CREATE INDEX idx_organizations_plan ON organizations(plan);

CREATE TRIGGER trg_organizations_updated_at
    BEFORE UPDATE ON organizations
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ==================== ORGANIZATION MEMBERS ====================

CREATE TABLE organization_members (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id             UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role                organization_member_role NOT NULL DEFAULT 'MEMBER',
    joined_at           TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    invited_by          UUID REFERENCES users(id),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_org_members_unique ON organization_members(organization_id, user_id);
CREATE INDEX idx_org_members_user_id ON organization_members(user_id);
CREATE INDEX idx_org_members_org_id ON organization_members(organization_id);

CREATE TRIGGER trg_org_members_updated_at
    BEFORE UPDATE ON organization_members
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ==================== INVITATIONS ====================

CREATE TABLE invitations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email               VARCHAR(255) NOT NULL,
    email_normalized    VARCHAR(255) NOT NULL,
    role                organization_member_role NOT NULL DEFAULT 'MEMBER',
    token_hash          VARCHAR(64) NOT NULL,
    status              invitation_status NOT NULL DEFAULT 'PENDING',
    invited_by          UUID NOT NULL REFERENCES users(id),
    accepted_by         UUID REFERENCES users(id),
    accepted_at         TIMESTAMP WITH TIME ZONE,
    expires_at          TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_invitations_token_hash ON invitations(token_hash);
CREATE INDEX idx_invitations_email_org ON invitations(email_normalized, organization_id)
    WHERE status = 'PENDING';
CREATE INDEX idx_invitations_org_id ON invitations(organization_id);

-- ==================== ACTIVITY LOGS (business events) ====================

CREATE TABLE activity_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id         UUID REFERENCES users(id) ON DELETE SET NULL,
    entity_type     VARCHAR(50) NOT NULL,        -- 'task', 'project', 'member', etc.
    entity_id       UUID NOT NULL,
    action          VARCHAR(100) NOT NULL,        -- 'created', 'updated', 'deleted', etc.
    old_value       JSONB,                        -- previous state (no PII)
    new_value       JSONB,                        -- new state (no PII)
    metadata        JSONB NOT NULL DEFAULT '{}',
    correlation_id  VARCHAR(36),
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Immutable — append-only
CREATE INDEX idx_activity_logs_org_entity ON activity_logs(organization_id, entity_type, entity_id);
CREATE INDEX idx_activity_logs_user_id ON activity_logs(user_id);
CREATE INDEX idx_activity_logs_created_at ON activity_logs(created_at DESC);
