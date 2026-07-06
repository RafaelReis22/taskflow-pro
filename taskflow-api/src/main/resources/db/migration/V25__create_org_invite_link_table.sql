-- Link de convite geral da organização — complementa o convite por
-- e-mail (invitations), não substitui: um único link reutilizável por
-- organização, sempre com papel MEMBER, que o dono/admin pode desativar
-- ou regenerar a qualquer momento (invalidando o anterior).
-- token guardado direto (não hasheado): diferente do convite por
-- e-mail (que é entregue uma vez só e pode ficar só com o hash), este
-- link precisa ser reexibido pro dono toda vez que ele reabrir a tela
-- — teria que reconstruir o valor original a partir do hash, o que não
-- é possível. Continua sendo tão imprevisível quanto (32 bytes
-- aleatórios via SecureRandom), só não passa por hashing adicional.
CREATE TABLE org_invite_links (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id     UUID NOT NULL UNIQUE REFERENCES organizations(id) ON DELETE CASCADE,
    token               VARCHAR(64) NOT NULL,
    enabled             BOOLEAN NOT NULL DEFAULT true,
    created_by          UUID NOT NULL REFERENCES users(id),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_org_invite_links_token ON org_invite_links(token);
