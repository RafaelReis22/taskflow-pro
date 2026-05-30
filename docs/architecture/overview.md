# TaskFlow Pro — Arquitetura

## Visão Geral

```
Browser → Next.js (BFF) → Spring Boot API → PostgreSQL
                                          → Redis
                                          → S3 / Cloudflare R2
                                          → Stripe
                                          → Resend / SMTP
```

## Frontend (Next.js 15 + React 19)

- **BFF proxy**: `src/app/api/[...path]/route.ts` encaminha todas as chamadas ao backend
- **Autenticação**: Cookies HttpOnly via BFF — nenhum token no cliente
- **State**: Zustand (auth + org), TanStack Query (server state)
- **UI**: Tailwind CSS, Radix UI, shadcn/ui

## Backend (Spring Boot 3.3 + Java 21)

Arquitetura Clean Architecture com 10 módulos:

```
auth/         → JWT, refresh token rotation, verificação de e-mail
user/         → Perfil, LGPD (exportação, anonimização)
organization/ → Multi-tenancy, membros, convites
project/      → Projetos, labels, membros de projeto
task/         → Kanban, comentários, assignees
attachment/   → Upload S3 com quota por plano
notification/ → Notificações em tempo real (SSE)
webhook/      → Webhooks com entrega e retry
export/       → Exportação assíncrona (JSON/CSV)
billing/      → Stripe, planos, trial 14 dias
shared/       → Config, segurança, exceções, rate limiting
```

## Segurança

- JWT assimétrico (RS256) com rotação de refresh token
- Rate limiting: 5 tentativas/15min (login), 100 req/min (API geral)
- Row Level Security (PostgreSQL) para multi-tenancy
- HttpOnly cookies — nunca localStorage
- CSP, HSTS, X-Frame-Options nos headers
- Audit log de todas as ações sensíveis
- OPA Policies para autorização declarativa

## Observabilidade

- **Metrics**: Prometheus + Grafana (`/observability/grafana`)
- **Tracing**: OpenTelemetry → Jaeger (`/observability/jaeger`)
- **Logs**: Loki + Promtail (`/observability/loki`)
- **Alertas**: Alertmanager (`/observability/alertmanager`)

## Banco de Dados

PostgreSQL 16 com:
- Flyway migrations (`V1__` a `V11__`)
- Row Level Security habilitado
- Soft delete em projetos e tarefas
- Audit timestamps em todas as entidades

## Infra / Deploy

- Docker Compose (dev + prod)
- GitHub Actions CI/CD
- JaCoCo coverage gate (76% linhas)
- Checkstyle + SpotBugs
- ArchUnit para validar arquitetura em testes
