# TaskFlow Pro — API Reference

Base URL: `https://api.taskflowpro.com.br/api/v1`

Documentação interativa disponível em: `GET /swagger-ui.html`  
OpenAPI spec em: `GET /v3/api-docs`

## Autenticação

Todos os endpoints (exceto os públicos abaixo) requerem cookie `access_token` (HttpOnly, Secure).

### Endpoints Públicos

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/auth/register` | Criar conta |
| POST | `/auth/login` | Login |
| POST | `/auth/logout` | Logout |
| POST | `/auth/refresh` | Renovar access token |
| POST | `/auth/forgot-password` | Solicitar reset de senha |
| POST | `/auth/reset-password` | Redefinir senha |
| GET  | `/auth/verify-email` | Verificar e-mail |
| GET  | `/invitations/preview` | Prévia de convite (público) |

## Módulos

| Módulo | Prefixo | Descrição |
|--------|---------|-----------|
| Auth | `/auth` | Registro, login, tokens, verificação |
| Users | `/users` | Perfil, exportação LGPD, anonimização |
| Organizations | `/organizations` | CRUD de organizações |
| Members | `/organizations/{id}/members` | Membros da organização |
| Invitations | `/organizations/{id}/invitations` | Convites |
| Projects | `/organizations/{id}/projects` | Projetos |
| Tasks | `/projects/{id}/tasks` | Tarefas (Kanban) |
| Attachments | `/attachments` | Upload de arquivos (S3) |
| Notifications | `/notifications` | Notificações em tempo real |
| Webhooks | `/webhooks` | Webhooks de integração |
| Exports | `/exports` | Exportação assíncrona |
| Billing | `/billing` | Assinatura Stripe |

## Paginação

Endpoints de listagem aceitam `?page=0&size=20&sort=createdAt,desc`.

## Erros

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Descrição do erro",
  "path": "/api/v1/...",
  "timestamp": "2026-06-29T12:00:00Z"
}
```

Códigos de status relevantes:
- `402` — Limite de plano atingido (storage, membros, projetos)
- `422` — Limite do plano atual (upgrade necessário)
- `429` — Rate limit excedido
