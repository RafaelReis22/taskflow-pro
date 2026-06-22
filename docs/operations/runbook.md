# Runbook Operacional

## Desenvolvimento Local

Subir tudo localmente:

```bash
make dev
```

Rodar apenas a infraestrutura:

```bash
make infra-up
```

Rodar API:

```bash
make api-run
```

Rodar web:

```bash
make web-dev
```

Validar qualidade:

```bash
make quality
```

Executar smoke checks comerciais:

```bash
make test
```

## Banco Dev Quebrado

Sintoma:

```text
FATAL: role "taskflow" does not exist
```

Causas comuns:

- Postgres local do sistema ouvindo em `5432`.
- Volume Docker antigo inicializado com outro usuario.

O Compose expõe o Postgres do projeto em `15432`; use `DB_PORT=15432` ao rodar a API fora do Docker.

Se nao houver dados locais importantes:

```bash
make infra-reset
```

Se houver dados importantes, crie dump antes de resetar ou corrija a role manualmente dentro do Postgres.

## OPA Unhealthy

Verificar logs:

```bash
docker compose logs opa
```

Checar se as policies estao montadas:

```bash
docker compose exec opa ls -R /policies
```

Validar health:

```bash
curl http://localhost:8181/health
```

## Stripe Webhooks

Eventos minimos:

- `checkout.session.completed`
- `customer.subscription.updated`
- `customer.subscription.deleted`
- `invoice.payment_failed`
- `invoice.payment_succeeded`
- `customer.subscription.trial_will_end`

Endpoint:

```text
https://SEU_DOMINIO/api/v1/billing/webhook
```

## Incidente de Producao

1. Confirmar status da API em `/actuator/health`.
2. Verificar logs da API.
3. Verificar banco, Redis e RabbitMQ.
4. Conferir fila de webhooks/e-mails.
5. Atualizar pagina de status, se publica.
6. Comunicar clientes afetados.
7. Abrir postmortem simples com causa, impacto e prevencao.

## Backup e Restore

```bash
# Gera o dump (local ou produção, via variáveis de ambiente)
./scripts/backup-db.sh

# Restaura em um banco de teste separado (não sobrescreve o banco real)
./scripts/restore-db.sh backups/taskflow-<db>-<timestamp>.dump
```

Rehearsal completo antes de vender (repita em staging real, não só localmente):

1. `./scripts/backup-db.sh` — gera o dump (envia pro S3/R2 se `S3_BUCKET` estiver setado).
2. `./scripts/restore-db.sh <dump>` — restaura em `taskflow_restore_test`, banco isolado.
3. Suba a API apontando pro banco restaurado (`DB_NAME=taskflow_restore_test`).
4. Valide manualmente: login, orgs, projetos, tarefas, billing e anexos.

Sem o passo 4 feito de verdade, backup ainda nao conta como garantia operacional —
os scripts automatizam 1-2, mas a validação funcional continua manual por design.

Agende `backup-db.sh` via cron diário em produção. Rotação de chaves JWT: ver
`scripts/rotate-jwt-keys.sh` (seguro sem downtime — access tokens duram 15min e
refresh tokens não dependem da chave RSA).
