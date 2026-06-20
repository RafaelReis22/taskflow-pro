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

Antes de vender, este procedimento precisa estar testado em staging:

1. Gerar backup do Postgres.
2. Restaurar em banco limpo.
3. Subir API apontando para o banco restaurado.
4. Validar login, orgs, projetos, tarefas, billing e anexos.

Sem restore testado, backup ainda nao conta como garantia operacional.
