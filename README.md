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

### Interface
- Quadro no estilo Jira + Trello: estrutura de projeto (lateral, caminho, barra de progresso) com cartões em listas
- Roxo como cor de destaque, neutros frios, fonte IBM Plex Sans; modo claro e escuro
- Landing com faixa roxa e prévia do quadro; telas de autenticação divididas (formulário + painel roxo com cartões). Os cartões de exemplo usam o mesmo `TaskCardBody` do app, com dados em `components/marketing/sampleBoard.ts`
- Tokens de cor em `taskflow-web/src/styles/globals.css` (prioridade, prazo e progresso têm tokens próprios)
- Rótulos e cores de situação/prioridade/prazo centralizados em `taskflow-web/src/lib/task-display.ts`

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

---

## Todos os endereços locais (`localhost`)

Referência completa de tudo que roda na sua máquina com `make dev` / `docker compose up`.

| URL | O que é | Login/observação |
|---|---|---|
| http://localhost:3000 | **App web** (Next.js) — é isso que você abre no navegador | — |
| http://localhost:8080 | **API backend** (Spring Boot) — o frontend fala com ela via proxy interno, você normalmente não acessa direto | `GET /actuator/health` pra checar se está no ar |
| http://localhost:8080/swagger-ui/index.html | **Swagger** — documentação/teste interativo de todos os endpoints da API | Sem login em dev; desativado em produção |
| http://localhost:8080/api-docs | JSON cru do OpenAPI (usado pelo Swagger acima) | — |
| http://localhost:8025 | **MailHog** — captura todos os e-mails enviados em dev (verificação de cadastro, redefinição de senha, convites) em vez de mandar de verdade | Sem login |
| http://localhost:15432 | **Postgres** (porta exposta do container; a porta interna real é 5432) | Usuário/senha do `.env` (`DB_USER`/`DB_PASSWORD`) |
| http://localhost:6379 | **Redis** (cache, rate limit, sessões) | Senha do `.env` (`REDIS_PASSWORD`) |
| http://localhost:5672 | **RabbitMQ** — protocolo AMQP usado pela API | Usuário/senha do `.env` |
| http://localhost:15672 | **RabbitMQ Management UI** — painel visual das filas | `RABBITMQ_USER`/`RABBITMQ_PASSWORD` do `.env` (padrão dev: `taskflow` / `rabbitmq_dev_pass`) |
| http://localhost:8181 | **OPA** (Open Policy Agent) — motor de autorização | Sem UI, só API |
| http://localhost:16686 | **Jaeger** — rastreamento distribuído (trace de requisições ponta a ponta) | Sem login |
| http://localhost:9090 | **Prometheus** — métricas cruas | Sem login |
| http://localhost:3001 | **Grafana** — dashboards em cima do Prometheus/Loki | `GRAFANA_USER`/`GRAFANA_PASSWORD` do `.env` (padrão dev: `admin` / `grafana_dev_pass`) |
| http://localhost:9093 | **Alertmanager** — alertas do Prometheus | Sem login |
| http://localhost:4317 / :4318 | **OTEL Collector** (gRPC/HTTP) — recebe telemetria da API, não se acessa direto no navegador | — |

> Nem tudo sobe junto: `make dev` sobe API + web + infraestrutura básica (Postgres/Redis/RabbitMQ/OPA/MailHog).
> A stack de observabilidade (Jaeger/Prometheus/Grafana/Alertmanager/OTEL) é opcional — suba com o comando da seção 5 acima.

### Login com Google não funciona em dev — isso é esperado

O botão "Continuar com Google" precisa de credenciais reais do Google Cloud Console
(`GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET`), que não vêm configuradas por padrão —
sem elas, o clique retorna erro 500. Veja o passo a passo para ativar em
`taskflow-api/.env.example` (seção "GOOGLE OAUTH2"). Login por e-mail/senha
funciona normalmente sem isso.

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
