-- Domínio de e-mail que a config de SSO se aplica (ex: "empresa.com.br").
-- Só o campo — o redirecionamento automático de login por domínio ainda não
-- está implementado, é um trabalho maior à parte.
ALTER TABLE sso_configs ADD COLUMN email_domain TEXT;
