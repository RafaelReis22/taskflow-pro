package taskflow.organization

import rego.v1
import data.taskflow.shared.roles

# Qualquer usuário autenticado pode criar uma organização
allow if {
    input.path == "/api/v1/organizations"
    input.method == "POST"
    input.user.id != ""
}

# Membros podem listar organizações às quais pertencem
allow if {
    input.path == "/api/v1/organizations"
    input.method == "GET"
    input.user.id != ""
}

# Leitura da organização: qualquer membro
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/organizations/[^/]+$`, input.path)
    roles.org_member(input.user, input.org_id)
}

# Atualizar organização: apenas OWNER ou ADMIN
allow if {
    input.method in ["PUT", "PATCH"]
    regex.match(`^/api/v1/organizations/[^/]+$`, input.path)
    roles.org_admin(input.user, input.org_id)
}

# Deletar organização: apenas OWNER
allow if {
    input.method == "DELETE"
    regex.match(`^/api/v1/organizations/[^/]+$`, input.path)
    roles.org_owner(input.user, input.org_id)
}

# Gerenciar membros: OWNER ou ADMIN
allow if {
    regex.match(`^/api/v1/organizations/[^/]+/members`, input.path)
    roles.org_admin(input.user, input.org_id)
}

# Listar membros: qualquer membro
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/organizations/[^/]+/members`, input.path)
    roles.org_member(input.user, input.org_id)
}

# Convites: OWNER ou ADMIN pode convidar; membro pode aceitar o próprio convite
allow if {
    input.method == "POST"
    regex.match(`^/api/v1/organizations/[^/]+/invitations$`, input.path)
    roles.org_admin(input.user, input.org_id)
}

allow if {
    input.method == "POST"
    regex.match(`^/api/v1/organizations/[^/]+/invitations/accept`, input.path)
    input.user.id != ""
}
