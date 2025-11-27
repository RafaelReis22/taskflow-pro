-- Módulo de Notificações: tabela notifications
-- O tipo notification_type já foi criado em V1

CREATE TABLE notifications (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type         notification_type NOT NULL,
    title        VARCHAR(255) NOT NULL,
    message      TEXT,
    entity_type  VARCHAR(50),
    entity_id    UUID,
    is_read      BOOLEAN NOT NULL DEFAULT false,
    read_at      TIMESTAMP WITH TIME ZONE,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_id       ON notifications(user_id) WHERE is_read = false;
CREATE INDEX idx_notifications_user_created  ON notifications(user_id, created_at DESC);
CREATE INDEX idx_notifications_entity        ON notifications(entity_type, entity_id) WHERE entity_id IS NOT NULL;
