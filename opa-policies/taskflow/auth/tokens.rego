package taskflow.auth.tokens

# ==================== POLÍTICAS DE TOKEN ====================
# Validações adicionais além do JWT (claims, contexto)

# Token de acesso válido para a organização solicitada
valid_org_context(input) if {
    input.user.orgId == input.resource.orgId
}

# Usuário ativo (não suspenso)
active_user(input) if {
    input.user.status == "ACTIVE"
}

# Token não está revogado (verificado via Redis no backend)
# OPA não verifica Redis diretamente — a revogação é responsabilidade do JwtFilter
