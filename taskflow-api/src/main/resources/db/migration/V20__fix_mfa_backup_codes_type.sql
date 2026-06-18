-- Converte mfa_backup_codes de TEXT[] para TEXT
-- V16 tentou adicionar como TEXT mas a coluna já existia como TEXT[] (de V2).
-- A aplicação armazena os códigos como string separada por vírgulas, não como array.
ALTER TABLE users
    ALTER COLUMN mfa_backup_codes TYPE TEXT
        USING CASE
            WHEN mfa_backup_codes IS NULL THEN NULL
            ELSE array_to_string(mfa_backup_codes, ',')
        END;
