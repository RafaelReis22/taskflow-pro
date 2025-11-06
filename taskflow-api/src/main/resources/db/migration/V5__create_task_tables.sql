-- Módulo de Tarefas: tabelas tasks, task_assignees e task_comments
-- Os tipos task_status e task_priority já foram criados em V1

CREATE TABLE tasks (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id          UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    parent_task_id      UUID REFERENCES tasks(id) ON DELETE CASCADE,
    title               VARCHAR(500) NOT NULL,
    description         TEXT,
    status              task_status NOT NULL DEFAULT 'TODO',
    priority            task_priority NOT NULL DEFAULT 'NONE',
    assignee_id         UUID REFERENCES users(id) ON DELETE SET NULL,
    reporter_id         UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    due_date            DATE,
    estimated_hours     NUMERIC(6, 2),
    actual_hours        NUMERIC(6, 2),
    position            INTEGER NOT NULL DEFAULT 0,
    deleted_at          TIMESTAMP WITH TIME ZONE,
    deleted_by          UUID REFERENCES users(id),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE TABLE task_assignees (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id      UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assigned_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    assigned_by  UUID REFERENCES users(id),
    UNIQUE (task_id, user_id)
);

CREATE TABLE task_comments (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    task_id     UUID NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    author_id   UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    content     TEXT NOT NULL,
    deleted_at  TIMESTAMP WITH TIME ZONE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Índices de busca e filtragem
CREATE INDEX idx_tasks_project_id     ON tasks(project_id)                  WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_assignee_id    ON tasks(assignee_id)                 WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_reporter_id    ON tasks(reporter_id)                 WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_status         ON tasks(project_id, status)          WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_priority       ON tasks(project_id, priority)        WHERE deleted_at IS NULL;
CREATE INDEX idx_tasks_due_date       ON tasks(project_id, due_date)        WHERE deleted_at IS NULL AND due_date IS NOT NULL;
CREATE INDEX idx_tasks_parent         ON tasks(parent_task_id)              WHERE deleted_at IS NULL;
CREATE INDEX idx_task_assignees_user  ON task_assignees(user_id);
CREATE INDEX idx_task_comments_task   ON task_comments(task_id)             WHERE deleted_at IS NULL;
