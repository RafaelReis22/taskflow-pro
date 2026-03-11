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
docker-compose up -d postgres redis rabbitmq opa mailhog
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
```

Principais variáveis do backend:

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/taskflow` | URL do banco |
| `DB_USERNAME` | `taskflow` | Usuário do banco |
| `DB_PASSWORD` | — | Senha do banco |
| `REDIS_HOST` | `localhost` | Host do Redis |
| `REDIS_PASSWORD` | — | Senha do Redis |
| `RABBITMQ_HOST` | `localhost` | Host do RabbitMQ |
| `RABBITMQ_USER` | `guest` | Usuário do RabbitMQ |
| `RABBITMQ_PASSWORD` | `guest` | Senha do RabbitMQ |
| `FRONTEND_URL` | `http://localhost:3000` | URL do frontend (CORS) |
| `ATTACHMENT_STORAGE_PATH` | `/tmp/taskflow-attachments` | Diretório de anexos |

> Segredos nunca são expostos em variáveis `NEXT_PUBLIC_`. Toda comunicação sensível passa exclusivamente pelo backend.

---

## Testes

```bash
cd taskflow-api

# Todos os testes unitários
./mvnw test

# Cobertura (relatório em target/site/jacoco/index.html)
./mvnw verify

# SpotBugs
./mvnw spotbugs:check

# Checkstyle
./mvnw checkstyle:check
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

## Licença

MIT
