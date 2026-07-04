-- Papel de administrador do sistema (painel /admin), separado dos papéis
-- de organização/projeto. Sem isso não existe NENHUMA forma de conceder
-- acesso ao painel admin — User.getRole() sempre retornava um valor fixo.
ALTER TABLE users ADD COLUMN is_system_admin BOOLEAN NOT NULL DEFAULT false;
