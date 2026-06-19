# TaskFlow Pro

SaaS empresarial de gerenciamento de projetos e tarefas, construído com **Java 21 + Spring Boot 3** no backend e **Next.js 15 + React 19** no frontend.

---

## Stack

### Backend
| Tecnologia | Versão |
|---|---|
| Java | 21 |
| Spring Boot | 3.3.5 |
| PostgreSQL | 16 |
| Flyway | — |
| Redis | 7 |
| RabbitMQ | 3.12 |
| OPA (Open Policy Agent) | latest |

### Frontend
| Tecnologia | Versão |
|---|---|
| Next.js | 15 |
| React | 19 |
| TypeScript | — |
| Tailwind CSS | — |
| TanStack Query | — |
| Zustand | — |

### Qualidade & Segurança
- JUnit 5 + Mockito + Testcontainers
- JaCoCo (cobertura mínima 80%)
- Checkstyle + SpotBugs + PMD
- OWASP Dependency Check
- ArchUnit (testes de arquitetura)
- CodeQL (SAST)

### Observabilidade
- OpenTelemetry Collector
- Jaeger (rastreamento distribuído)
- Prometheus + Grafana
- Loki (logs)
- MailHog (e-mails em dev)

---

## Arquitetura

Clean Architecture com separação em camadas por módulo:

```
domain/          → entidades, enums, regras de negócio puras
application/     → serviços, portas de entrada/saída, DTOs, eventos
infrastructure/  → JPA, adapters HTTP, storage, e-mail
presentation/    → controllers REST, OpenAPI
```

Módulos implementados:

| Módulo | Descrição |
|---|---|
| `auth` | Autenticação JWT com Refresh Token Rotation, cookies HttpOnly |
| `user` | Cadastro, perfil e gerenciamento de usuários |
| `organization` | Multi-tenancy, membros com RBAC (OWNER/ADMIN/MEMBER/VIEWER) |
| `project` | Projetos por organização, membros e permissões |
| `task` | Tarefas com subtarefas, prioridade, status, atribuição |
| `notification` | Notificações in-app assíncronas via eventos Spring |
| `webhook` | Webhooks com HMAC-SHA256, reentregas e histórico |
| `attachment` | Upload/download de arquivos com soft delete |
| `export` | Exportação assíncrona de tarefas em CSV e PDF |

---

## Pré-requisitos

- Docker + Docker Compose
- JDK 21
- Node.js 20+
- Maven (ou use o wrapper `./mvnw`)

---

## Como rodar

### 1. Gerar chaves RSA (JWT)

```bash
chmod +x scripts/generate-keys.sh
./scripts/generate-keys.sh
```

### 2. Iniciar a infraestrutura

```bash
make infra-up
```

### 3. Backend

```bash
cd taskflow-api
./mvnw spring-boot:run
```

API disponível em `http://localhost:8080`  
Swagger UI em `http://localhost:8080/swagger-ui.html`

### 4. Frontend

```bash
cd taskflow-web
npm install
npm run dev
```

App disponível em `http://localhost:3000`

### 5. Observabilidade (opcional)

```bash
docker-compose up -d otel-collector jaeger prometheus grafana loki
```

| Serviço | URL |
|---|---|
| Jaeger | http://localhost:16686 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3001 |
| MailHog | http://localhost:8025 |
| RabbitMQ UI | http://localhost:15672 |

---

## Variáveis de ambiente

Copie o arquivo de exemplo e ajuste:

```bash
cp taskflow-api/.env.example taskflow-api/.env
cp taskflow-web/.env.example taskflow-web/.env.local
```

Principais variáveis do backend:

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_HOST` | `127.0.0.1` | Host do banco em dev |
| `DB_PORT` | `15432` | Porta do banco em dev fora do Docker |
| `DB_PORT_HOST` | `15432` | Porta exposta pelo Docker Compose |
| `DB_NAME` | `taskflow_dev` | Banco em dev |
| `DATABASE_URL` | — | URL JDBC completa para produção |
| `DB_USER` | `taskflow` | Usuário do banco |
| `DB_PASSWORD` | — | Senha do banco |
| `REDIS_HOST` | `localhost` | Host do Redis |
| `REDIS_PASSWORD` | — | Senha do Redis |
| `RABBITMQ_HOST` | `localhost` | Host do RabbitMQ |
| `RABBITMQ_USER` | `taskflow` | Usuário do RabbitMQ |
| `RABBITMQ_PASSWORD` | — | Senha do RabbitMQ |
| `FRONTEND_URL` | `http://localhost:3000` | URL do frontend (CORS) |
| `ATTACHMENT_STORAGE_PATH` | `/tmp/taskflow-attachments` | Diretório de anexos |
| `APP_STORAGE_TYPE` | `local` | `local` em dev ou `s3` em produção |
| `S3_BUCKET` | — | Bucket S3/R2 de anexos |
| `STRIPE_API_KEY` | — | Chave da API Stripe |
| `STRIPE_WEBHOOK_SECRET` | — | Secret do webhook Stripe |

> Segredos nunca são expostos em variáveis `NEXT_PUBLIC_`. Toda comunicação sensível passa exclusivamente pelo backend.

---

## Testes

```bash
# Todos os testes unitários
make api-test

# Validação rápida API + web
make quality

# Cobertura e integração (relatório em taskflow-api/target/site/jacoco/index.html)
make api-verify
```

O Compose expõe o Postgres em `15432` para evitar conflito com Postgres local em `5432`.

Se o Postgres local falhar com `FATAL: role "taskflow" does not exist`, você provavelmente está conectando no Postgres errado ou o volume Docker foi criado com outro usuário. Se não houver dados locais importantes:

```bash
make infra-reset
```

---

## Banco de dados

Migrações gerenciadas pelo Flyway:

| Versão | Descrição |
|---|---|
| V1 | Extensões PostgreSQL e tipos ENUM |
| V2 | Usuários, tokens e auditorias de autenticação |
| V3 | Organizações e membros |
| V4 | Projetos e membros de projeto |
| V5 | Tarefas, comentários e histórico |
| V6 | Notificações in-app |
| V7 | Webhooks e histórico de entregas |
| V8 | Anexos com soft delete |
| V9 | Exportações CSV e PDF |

---

## Segurança

- Autenticação via JWT com Refresh Token Rotation
- Cookies `HttpOnly`, `Secure`, `SameSite`
- RBAC por organização (OWNER / ADMIN / MEMBER / VIEWER)
- Rate limiting por endpoint
- Proteção contra brute force com account lockout
- HMAC-SHA256 em webhooks (`X-TaskFlow-Signature`)
- OWASP Dependency Check no CI/CD
- CodeQL SAST no CI/CD
- Nenhum segredo em variáveis `NEXT_PUBLIC_`

---

## CI/CD

GitHub Actions com os seguintes pipelines:

| Pipeline | Triggers |
|---|---|
| **Backend — Build, Test & Quality Gate** | push em `main` e `develop` |
| **Frontend — Build & Test** | push em `main` e `develop` |
| **Security Scan** (CodeQL) | push em `main` e `develop` |
| **OWASP Dependency Check** | push em `main` e `develop` |
| **Docker — Build Image** | push em `main` |

---

## Lançamento Comercial

Antes de vender publicamente, siga o checklist em [`docs/launch-readiness.md`](docs/launch-readiness.md).
Para incidentes, restore e rotina de operação, use [`docs/operations/runbook.md`](docs/operations/runbook.md).

---

## Licença

MIT
