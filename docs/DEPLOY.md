# Guia de Deploy em Produção — TaskFlow Pro

## Requisitos mínimos

| Serviço | Mínimo recomendado |
|---------|-------------------|
| Servidor (backend) | 2 vCPU, 2 GB RAM |
| Servidor (frontend) | Vercel / Netlify (Serverless) ou VPS 1 vCPU |
| PostgreSQL gerenciado | Supabase, Neon, Railway ou RDS (t3.micro) |
| Redis | Upstash Redis ou ElastiCache |
| Armazenamento S3 | AWS S3, Cloudflare R2, Backblaze B2 |
| Domínio + SSL | Necessário para cookies `Secure` e HSTS |

---

## 1. Variáveis de ambiente

### Backend (`taskflow-api`)

Copie `.env.example` e preencha todos os valores:

```bash
# Banco de dados
DATABASE_URL=jdbc:postgresql://host:5432/taskflow
DB_USER=taskflow
DB_PASSWORD=senha-forte-aqui

# Redis
REDIS_HOST=redis-host
REDIS_PORT=6379

# JWT (gere com ./scripts/generate-keys.sh)
JWT_PRIVATE_KEY_PATH=/app/keys/private.pem
JWT_PUBLIC_KEY_PATH=/app/keys/public.pem

# Stripe
STRIPE_API_KEY=sk_live_...
STRIPE_WEBHOOK_SECRET=whsec_...
STRIPE_PRICE_ID_PRO=price_...
STRIPE_PRICE_ID_BUSINESS=price_...

# E-mail transacional (Resend recomendado)
SPRING_MAIL_HOST=smtp.resend.com
SPRING_MAIL_PORT=465
SPRING_MAIL_USERNAME=resend
SPRING_MAIL_PASSWORD=re_...
APP_MAIL_FROM_EMAIL=noreply@seudominio.com

# URL do frontend
FRONTEND_URL=https://app.seudominio.com
ALLOWED_ORIGINS=https://app.seudominio.com

# Cookies de produção
COOKIE_DOMAIN=.seudominio.com

# S3
APP_STORAGE_TYPE=s3
AWS_ACCESS_KEY_ID=...
AWS_SECRET_ACCESS_KEY=...
AWS_S3_BUCKET=taskflow-prod
AWS_S3_REGION=us-east-1
```

### Frontend (`taskflow-web`)

```bash
NEXT_PUBLIC_API_URL=https://api.seudominio.com
NEXT_PUBLIC_APP_URL=https://app.seudominio.com
NEXT_PUBLIC_PLAUSIBLE_DOMAIN=app.seudominio.com   # analytics (opcional)
```

---

## 2. Gerar chaves RSA para JWT

```bash
./scripts/generate-keys.sh
# Cria: taskflow-api/src/main/resources/keys/private.pem
#        taskflow-api/src/main/resources/keys/public.pem
# Monte esses arquivos em /app/keys/ no container
```

---

## 3. Deploy do backend (Docker)

```bash
# Build da imagem
docker build -t taskflow-api:latest ./taskflow-api

# Rodar em produção
docker run -d \
  --name taskflow-api \
  -p 8080:8080 \
  --env-file .env.production \
  -v /caminho/local/keys:/app/keys:ro \
  taskflow-api:latest
```

Ou via `docker-compose.yml` com perfil de produção:

```bash
docker compose --profile production up -d
```

---

## 4. Deploy do frontend (Vercel — recomendado)

```bash
# Instalar Vercel CLI
npm i -g vercel

# Deploy
cd taskflow-web
vercel --prod
```

Configure as variáveis de ambiente no painel Vercel.

Para self-hosted:
```bash
npm run build
npm start   # porta 3000
```

---

## 5. Stripe — configuração de produção

1. Ative o modo **Live** no painel Stripe.
2. Crie os produtos e preços (Pro e Business).
3. Copie `STRIPE_PRICE_ID_PRO` e `STRIPE_PRICE_ID_BUSINESS` das price IDs.
4. Configure o webhook em `https://api.seudominio.com/api/v1/billing/webhook`:
   - `checkout.session.completed`
   - `invoice.payment_failed`
   - `customer.subscription.deleted`
   - `customer.subscription.updated`
5. Copie `STRIPE_WEBHOOK_SECRET` do painel.

---

## 6. E-mail transacional

Recomendação: **Resend** (domínio verificado, boa entregabilidade, gratuito até 3.000/mês).

1. Verifique seu domínio em resend.com.
2. Crie uma API key.
3. Configure as variáveis SMTP no backend.

E-mails enviados pelo sistema:
- Verificação de e-mail ao cadastro
- Convite de membro
- Reset de senha
- Notificação de pagamento falhou
- Trial expirando

---

## 7. Backups automáticos

Configure um cron diário (no servidor ou GitHub Actions):

```bash
# Exemplo de cron às 2h diariamente
0 2 * * * DB_HOST=prod-db DB_PASSWORD=$DB_PASS S3_BUCKET=taskflow-backups ./scripts/backup-db.sh
```

Teste de restore (fazer mensalmente):
```bash
./scripts/restore-db.sh backups/taskflow-taskflow_dev-YYYYMMDD.dump
```

---

## 8. HTTPS e headers de segurança

Configure no proxy reverso (Nginx/Caddy/Traefik):

```nginx
add_header Strict-Transport-Security "max-age=31536000; includeSubDomains; preload" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-Frame-Options "DENY" always;
add_header Referrer-Policy "strict-origin-when-cross-origin" always;
```

---

## 9. Rotação de chaves JWT

Execute periodicamente (recomendado a cada 90 dias):

```bash
./scripts/rotate-jwt-keys.sh
# Reinicia o backend para aplicar as novas chaves
```

---

## 10. Monitoramento (opcional mas recomendado)

O `docker-compose.yml` inclui stack de observabilidade:
- Prometheus + Grafana: `http://servidor:3001`
- Jaeger (traces): `http://servidor:16686`
- Loki (logs): integrado ao Grafana

Para ambientes simples, configure pelo menos:
- **Sentry**: para captura de erros do frontend e backend
- **Uptime Kuma** ou **Better Uptime**: para alertas de disponibilidade
- **Alertas de e-mail**: quando `actuator/health` retornar DOWN

---

## 11. Checklist pré-lançamento

- [ ] Domínio com HTTPS configurado
- [ ] Todos os secrets em variáveis de ambiente (não no código)
- [ ] Stripe em modo Live com webhook funcionando
- [ ] Domínio de e-mail verificado (SPF, DKIM, DMARC)
- [ ] Backup diário configurado e restore testado
- [ ] OPA policies deployadas com o container
- [ ] Páginas legais publicadas: `/terms`, `/privacy`, `/refund`, `/support`
- [ ] E-mails transacionais testados de ponta a ponta
- [ ] Teste multi-tenant: usuário de org A não acessa org B
- [ ] Teste de carga básico: login + dashboard + kanban
- [ ] Monitoramento ativo com alerta de downtime

Ver também: [docs/operations/runbook.md](operations/runbook.md) e [docs/launch-readiness.md](launch-readiness.md)
