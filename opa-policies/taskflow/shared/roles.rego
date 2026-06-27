package taskflow.shared.roles

# ==================== HIERARQUIA DE ROLES ====================
# Roles de organização: OWNER > ADMIN > MEMBER > VIEWER
# Roles de projeto: MANAGER > MEMBER > VIEWER

# Verifica se o usuário é owner da organização
org_owner(user, org_id) if {
    user.orgId == org_id
    user.role == "OWNER"
}

# Verifica se o usuário é admin da organização
org_admin(user, org_id) if {
    user.orgId == org_id
    user.role in ["ADMIN", "OWNER"]
}

# Verifica se o usuário é membro ativo da organização
org_member(user, org_id) if {
    user.orgId == org_id
    user.role in ["MEMBER", "ADMIN", "OWNER"]
}

# Verifica se o usuário tem ao menos acesso de leitura
org_viewer(user, org_id) if {
    user.orgId == org_id
    user.role in ["VIEWER", "MEMBER", "ADMIN", "OWNER"]
}

# Admin do sistema (suporte interno)
system_admin(user) if {
    user.role == "SYSTEM_ADMIN"
}
