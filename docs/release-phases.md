# Fases de Entrega

Este arquivo registra a separacao recomendada dos commits para preparar o TaskFlow Pro para beta pago e venda publica.

## Fase 1: Runtime e Testes

Objetivo: remover bloqueios que impedem o projeto de rodar e ser validado.

Inclui:

- Dependencias OpenTelemetry coerentes.
- Exporter de metricas OTel desativado quando Micrometer Prometheus ja e usado.
- Mockito configurado para rodar no JDK local sem self-attach.
- Infra dev recriavel via Docker.

Validacao:

- `make api-test`
- `make web-build`
- `make web-check`

## Fase 2: Operacao Local e Producao

Objetivo: padronizar comandos e variaveis para desenvolvimento, staging e producao.

Inclui:

- `Makefile` com comandos de dev/quality.
- `.env.example` alinhados aos YAMLs.
- Storage local/S3 configurado de forma consistente.
- Healthcheck do OPA compativel com imagem static.
- README corrigido.

Validacao:

- `make infra-up`
- `make quality`

## Fase 3: Readiness Comercial

Objetivo: deixar explicito o que falta para vender sem depender de memoria ou achismo.

Inclui:

- Checklist de beta pago.
- Checklist de venda publica.
- Runbook operacional.
- Lista de secrets e dependencias externas.
- Processo minimo de incidente, backup e restore.

Validacao:

- Revisao manual dos documentos.
- Execucao do checklist antes de expor clientes reais.
