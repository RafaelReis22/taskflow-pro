-- O painel "Atividade recente" de um projeto sempre aparecia vazio porque
-- nada no sistema gravava um AuditLog para eventos de projeto/tarefa —
-- só login/senha/MFA. Esses valores viabilizam registrar essas ações.
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'TASK_CREATED';
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'TASK_STATUS_CHANGED';
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'TASK_DELETED';
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'PROJECT_CREATED';
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'COMMENT_ADDED';
ALTER TYPE audit_action ADD VALUE IF NOT EXISTS 'MEMBER_ADDED';
