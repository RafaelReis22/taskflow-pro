CREATE TABLE drip_email_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    email_type  VARCHAR(50) NOT NULL,
    sent_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, email_type)
);

CREATE INDEX idx_drip_log_user ON drip_email_log(user_id);
