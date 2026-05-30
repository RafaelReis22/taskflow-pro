package taskflow.task

import rego.v1
import data.taskflow.shared.roles

# Criar tarefa: MANAGER ou MEMBER do projeto
allow if {
    input.method == "POST"
    regex.match(`^/api/v1/projects/[^/]+/tasks$`, input.path)
    input.project_role in ["MANAGER", "MEMBER"]
}

# Listar tarefas: qualquer membro do projeto
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/projects/[^/]+/tasks`, input.path)
    input.project_role in ["MANAGER", "MEMBER", "VIEWER"]
}

# Ler tarefa: qualquer membro do projeto
allow if {
    input.method == "GET"
    regex.match(`^/api/v1/tasks/[^/]+$`, input.path)
    input.project_role in ["MANAGER", "MEMBER", "VIEWER"]
}

# Atualizar tarefa: MANAGER ou MEMBER (mas não VIEWER)
allow if {
    input.method in ["PUT", "PATCH"]
    regex.match(`^/api/v1/tasks/[^/]+$`, input.path)
    input.project_role in ["MANAGER", "MEMBER"]
}

# Deletar tarefa: apenas MANAGER do projeto ou ADMIN da org
allow if {
    input.method == "DELETE"
    regex.match(`^/api/v1/tasks/[^/]+$`, input.path)
    input.project_role in ["MANAGER"]
}

allow if {
    input.method == "DELETE"
    regex.match(`^/api/v1/tasks/[^/]+$`, input.path)
    roles.org_admin(input.user, input.org_id)
}

# Comentários: MANAGER ou MEMBER podem criar; dono pode deletar o próprio
allow if {
    input.method == "POST"
    regex.match(`^/api/v1/tasks/[^/]+/comments$`, input.path)
    input.project_role in ["MANAGER", "MEMBER"]
}

allow if {
    input.method == "DELETE"
    regex.match(`^/api/v1/tasks/[^/]+/comments/[^/]+$`, input.path)
    input.comment_author_id == input.user.id
}

allow if {
    input.method == "DELETE"
    regex.match(`^/api/v1/tasks/[^/]+/comments/[^/]+$`, input.path)
    input.project_role in ["MANAGER"]
}

# Anexos: MANAGER ou MEMBER podem fazer upload; VIEWER só visualiza
allow if {
    input.method == "POST"
    regex.match(`^/api/v1/attachments`, input.path)
    input.project_role in ["MANAGER", "MEMBER"]
}

allow if {
    input.method == "GET"
    regex.match(`^/api/v1/attachments`, input.path)
    input.project_role in ["MANAGER", "MEMBER", "VIEWER"]
}
