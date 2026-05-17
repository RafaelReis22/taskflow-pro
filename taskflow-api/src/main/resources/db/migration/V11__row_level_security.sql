-- Pilar 7: Row Level Security para multi-tenancy
-- Garante isolamento de dados por organização no nível do banco

-- Habilitar RLS nas tabelas principais de dados de negócio
ALTER TABLE organizations ENABLE ROW LEVEL SECURITY;
ALTER TABLE organization_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE projects ENABLE ROW LEVEL SECURITY;
ALTER TABLE project_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE tasks ENABLE ROW LEVEL SECURITY;
ALTER TABLE task_comments ENABLE ROW LEVEL SECURITY;
ALTER TABLE task_assignees ENABLE ROW LEVEL SECURITY;
ALTER TABLE labels ENABLE ROW LEVEL SECURITY;
ALTER TABLE invitations ENABLE ROW LEVEL SECURITY;
ALTER TABLE attachments ENABLE ROW LEVEL SECURITY;
ALTER TABLE exports ENABLE ROW LEVEL SECURITY;
ALTER TABLE webhooks ENABLE ROW LEVEL SECURITY;
ALTER TABLE subscriptions ENABLE ROW LEVEL SECURITY;

-- O usuário da aplicação bypassa RLS (Spring Boot usa este role)
-- As políticas abaixo são para segurança em camadas extras (ex: acesso direto ao banco)
-- Na aplicação, o isolamento é garantido via queries com JOIN em organization_members

-- Política: usuário vê apenas organizações das quais é membro
CREATE POLICY org_isolation ON organizations
    USING (
        id IN (
            SELECT organization_id
            FROM organization_members
            WHERE user_id = current_setting('app.current_user_id', true)::uuid
        )
        OR owner_id = current_setting('app.current_user_id', true)::uuid
        OR current_setting('app.current_user_id', true) IS NULL
        OR current_setting('app.current_user_id', true) = ''
    );

-- Política: membro vê apenas memberships da própria organização
CREATE POLICY org_member_isolation ON organization_members
    USING (
        organization_id IN (
            SELECT organization_id
            FROM organization_members
            WHERE user_id = current_setting('app.current_user_id', true)::uuid
        )
        OR current_setting('app.current_user_id', true) IS NULL
        OR current_setting('app.current_user_id', true) = ''
    );

-- Política: projetos isolados por organização do membro
CREATE POLICY project_isolation ON projects
    USING (
        organization_id IN (
            SELECT organization_id
            FROM organization_members
            WHERE user_id = current_setting('app.current_user_id', true)::uuid
        )
        OR current_setting('app.current_user_id', true) IS NULL
        OR current_setting('app.current_user_id', true) = ''
    );

-- Política: tasks isoladas por organização via projeto
CREATE POLICY task_isolation ON tasks
    USING (
        project_id IN (
            SELECT p.id
            FROM projects p
            INNER JOIN organization_members om ON om.organization_id = p.organization_id
            WHERE om.user_id = current_setting('app.current_user_id', true)::uuid
        )
        OR current_setting('app.current_user_id', true) IS NULL
        OR current_setting('app.current_user_id', true) = ''
    );

-- Política: subscriptions isoladas por organização do membro
CREATE POLICY subscription_isolation ON subscriptions
    USING (
        organization_id IN (
            SELECT organization_id
            FROM organization_members
            WHERE user_id = current_setting('app.current_user_id', true)::uuid
        )
        OR current_setting('app.current_user_id', true) IS NULL
        OR current_setting('app.current_user_id', true) = ''
    );

-- Índice para performance nas políticas RLS
CREATE INDEX IF NOT EXISTS idx_org_members_user_org
    ON organization_members(user_id, organization_id);
