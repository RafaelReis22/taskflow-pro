package taskflow.project

import rego.v1
import data.taskflow.shared.roles

# Criar projeto: membro da organização
allow if {
    input.method == "POST"
    regex.match(`^/api/v1/organizations/[^/]+/projects$`, input.path)
    roles.org_member(input.user, input.org_id)
}

# Listar projetos: qualquer membro da organização
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/organizations/[^/]+/projects`, input.path)
    roles.org_member(input.user, input.org_id)
}

# Ler projeto: membro da organização ou membro do projeto
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/projects/[^/]+$`, input.path)
    roles.org_member(input.user, input.org_id)
}

# Atualizar projeto: MANAGER do projeto ou ADMIN da organização
allow if {
    input.method in ["PUT", "PATCH"]
    regex.match(`^/api/v1/projects/[^/]+$`, input.path)
    input.project_role in ["MANAGER"]
}

allow if {
    input.method in ["PUT", "PATCH"]
    regex.match(`^/api/v1/projects/[^/]+$`, input.path)
    roles.org_admin(input.user, input.org_id)
}

# Arquivar/restaurar/deletar: MANAGER ou ADMIN da org
allow if {
    input.method in ["POST", "DELETE"]
    regex.match(`^/api/v1/projects/[^/]+/(archive|restore|delete)`, input.path)
    input.project_role in ["MANAGER"]
}

allow if {
    input.method in ["POST", "DELETE"]
    regex.match(`^/api/v1/projects/[^/]+`, input.path)
    roles.org_admin(input.user, input.org_id)
}

# Gerenciar membros do projeto: MANAGER ou ADMIN
allow if {
    regex.match(`^/api/v1/projects/[^/]+/members`, input.path)
    input.project_role in ["MANAGER"]
}

allow if {
    regex.match(`^/api/v1/projects/[^/]+/members`, input.path)
    roles.org_admin(input.user, input.org_id)
}
