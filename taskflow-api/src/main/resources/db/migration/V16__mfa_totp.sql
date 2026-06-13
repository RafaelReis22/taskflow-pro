ALTER TABLE users
    ADD COLUMN IF NOT EXISTS mfa_secret       VARCHAR(64),
    ADD COLUMN IF NOT EXISTS mfa_backup_codes TEXT;
