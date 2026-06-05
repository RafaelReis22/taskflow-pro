-- V12: OAuth2 provider support — Google login

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS provider        VARCHAR(50)  NOT NULL DEFAULT 'local',
    ADD COLUMN IF NOT EXISTS provider_id     VARCHAR(255),
    ADD COLUMN IF NOT EXISTS oauth_code      VARCHAR(64),
    ADD COLUMN IF NOT EXISTS oauth_code_exp  TIMESTAMP WITH TIME ZONE;

-- local users must have a password; OAuth users may not
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_provider_id
    ON users(provider, provider_id)
    WHERE provider_id IS NOT NULL AND deleted_at IS NULL;

-- one-time OAuth codes are ephemeral; index for fast lookup + expiry
CREATE INDEX IF NOT EXISTS idx_users_oauth_code
    ON users(oauth_code)
    WHERE oauth_code IS NOT NULL;
