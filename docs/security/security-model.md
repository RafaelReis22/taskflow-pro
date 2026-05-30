# TaskFlow Pro — Modelo de Segurança

## Autenticação

| Mecanismo | Detalhe |
|-----------|---------|
| Algoritmo JWT | RS256 (assimétrico) |
| Access token TTL | 15 minutos |
| Refresh token TTL | 7 dias |
| Rotação | Refresh rotation + detecção de replay |
| Armazenamento | Cookies HttpOnly, Secure, SameSite=Strict |
| Bloqueio de conta | 5 falhas → bloqueio 30 min |

## Autorização

Hierarquia de roles:

```
Sistema: SYSTEM_ADMIN
Organização: OWNER > ADMIN > MEMBER > VIEWER
Projeto: MANAGER > MEMBER > VIEWER
```

Políticas OPA em `/opa-policies/`:
- `billing/access.rego` — acesso ao billing
- `organization/access.rego` — CRUD de org e membros
- `project/access.rego` — CRUD de projetos
- `task/access.rego` — CRUD de tarefas, comentários e anexos

## Rate Limiting (Bucket4j)

| Endpoint | Limite |
|----------|--------|
| `POST /auth/login` | 5 tentativas / 15 min / IP |
| Demais endpoints | 100 req / min / IP |

## Dados Pessoais (LGPD)

- Exportação de dados: `GET /api/v1/users/me/export`
- Anonimização de conta: `DELETE /api/v1/users/me/anonymize`
- Dados de cartão: nunca armazenados (Stripe)
- Logs de auditoria: não incluem passwords, tokens, dados de cartão

## Multi-tenancy

Row Level Security (RLS) via PostgreSQL:
- Policy `tenant_isolation` garante que cada consulta retorna apenas dados da própria organização
- `app.current_org_id` configurado via `SET LOCAL` por request

## Headers de Segurança

```
Strict-Transport-Security: max-age=31536000; includeSubDomains; preload
X-Frame-Options: DENY
X-Content-Type-Options: nosniff
Referrer-Policy: strict-origin-when-cross-origin
Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=()
Content-Security-Policy: default-src 'none'; frame-ancestors 'none'; base-uri 'self'
```

## Segredos

Nenhum segredo no código-fonte. Configuração via variáveis de ambiente:

```
JWT_PRIVATE_KEY_PATH, JWT_PUBLIC_KEY_PATH
STRIPE_SECRET_KEY, STRIPE_WEBHOOK_SECRET
RESEND_API_KEY
AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, S3_BUCKET_NAME
SPRING_DATASOURCE_PASSWORD
REDIS_PASSWORD
```
