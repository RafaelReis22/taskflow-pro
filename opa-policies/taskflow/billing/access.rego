package taskflow.billing

import rego.v1
import data.taskflow.shared.roles

# Apenas OWNER da organização pode acessar e gerenciar billing
allow if {
    input.method in ["GET", "POST"]
    startswith(input.path, "/api/v1/billing")
    roles.org_owner(input.user, input.org_id)
}

# Webhook do Stripe é público (autenticado via assinatura Stripe-Signature)
allow if {
    input.path == "/api/v1/billing/webhook"
    input.method == "POST"
}

# Admin do sistema pode visualizar qualquer billing
allow if {
    input.method == "GET"
    startswith(input.path, "/api/v1/billing")
    roles.system_admin(input.user)
}
