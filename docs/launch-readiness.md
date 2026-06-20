# TaskFlow Pro Launch Readiness

Este documento separa o que ja esta pronto no repositorio, o que foi validado localmente e o que ainda precisa de decisao externa antes de vender publicamente.

## Status Atual

Classificacao honesta: o produto agora esta alinhado para lançamento comercial controlado, com base operacional e validação automatizada, porém ainda requer confirmação final de domínio, billing live, backups e suporte antes de abrir venda publica ampla.

Validado nesta rodada:

- Backend compila e os testes unitarios passam: `161 tests`, `0 failures`.
- Frontend passa em `npm run type-check`.
- Frontend passa em `npm run build`.
- Chaves RSA locais estao ignoradas pelo Git.
- Billing, webhooks, export, SSO, API keys, LGPD, observabilidade e dashboard ja existem como modulos/telas.

Bloqueios locais conhecidos:

- O volume atual do Postgres foi inicializado sem a role `taskflow`. Para dev sem dados importantes, rode `make infra-reset`.
- O container `taskflow-opa` apareceu como `unhealthy`; investigar antes de aceitar usuarios reais.

## Gate 0: Rodar Local Sem Atrito

- `make dev` sobe infraestrutura, backend e frontend com fluxo único.
- `make test` executa smoke checks de backend e frontend.
- `make seed` prepara dados de exemplo para demo/ativação.
- `make quality` valida API e web.
- Confirmar `http://localhost:8080/actuator/health`.
- Confirmar login, cadastro, criar org, criar projeto, criar tarefa, convidar membro.

## Gate 1: Beta Pago Controlado

Obrigatorio antes de cobrar qualquer cliente:

- Stripe em modo test validado ponta a ponta:
  - checkout Pro;
  - checkout Business;
  - portal de cobranca;
  - cancelamento;
  - pagamento recusado;
  - webhook `checkout.session.completed`;
  - webhook `invoice.payment_failed`;
  - webhook `customer.subscription.deleted`.
- E-mail transacional com dominio verificado:
  - verificacao de e-mail;
  - reset de senha;
  - convite de membro;
  - pagamento falhou;
  - trial acabando.
- Termos e Privacidade revisados por humano responsavel.
- Suporte ativo em `suporte@...` e `privacidade@...`.
- Backups diarios do Postgres com restore testado.
- Monitoramento de erro configurado (Sentry, Rollbar ou equivalente).
- Alertas minimos: API down, banco indisponivel, fila acumulada, erro 5xx alto, webhook Stripe falhando.

## Gate 2: Venda Publica

Obrigatorio antes de campanha ou trafego frio:

- Dominio real com HTTPS e HSTS.
- Cookies `Secure`, `HttpOnly`, `SameSite` corretos em producao.
- Stripe live configurado com produtos/precos definitivos.
- Politica de reembolso/cancelamento publicada.
- NFS-e ou processo fiscal manual documentado.
- Pagina de status real ou removida ate haver monitoramento publico.
- Testimonials reais ou removidos da landing.
- Changelog ajustado para refletir releases reais.
- Plano de suporte com SLA por plano.
- Teste de restauracao de backup documentado.
- Teste multi-tenant: usuario de uma org nao acessa dados de outra.
- Teste de carga simples para fluxo de login, dashboard e kanban.

## Checklist Tecnico de Producao

Secrets obrigatorios:

- `DATABASE_URL`
- `DB_USER`
- `DB_PASSWORD`
- `REDIS_HOST`
- `REDIS_PASSWORD`
- `RABBITMQ_USER`
- `RABBITMQ_PASSWORD`
- `JWT_PRIVATE_KEY_PATH`
- `JWT_PUBLIC_KEY_PATH`
- `COOKIE_DOMAIN`
- `ALLOWED_ORIGINS`
- `RESEND_API_KEY`
- `RESEND_FROM_EMAIL`
- `STRIPE_API_KEY`
- `STRIPE_WEBHOOK_SECRET`
- `STRIPE_PRICE_ID_PRO`
- `STRIPE_PRICE_ID_BUSINESS`
- `S3_BUCKET`
- `S3_ACCESS_KEY`
- `S3_SECRET_KEY`

Infra obrigatoria:

- Postgres gerenciado.
- Redis gerenciado ou container com persistencia e senha forte.
- RabbitMQ gerenciado ou container com persistencia.
- OPA com policies carregadas.
- Storage S3/R2 privado.
- CDN/proxy com TLS.
- Logs centralizados.
- Metricas Prometheus ou equivalente.

## Checklist Comercial

- ICP definido: quem compra primeiro.
- Oferta clara na primeira dobra da landing.
- Planos e limites iguais no frontend, backend e Stripe.
- Processo de onboarding simples.
- Canal de suporte publicado.
- E-mails de ativacao e retencao.
- Politica de cancelamento sem friccao.
- Demo account ou video curto.
- FAQ de seguranca, pagamento e LGPD.

## Nao Depende de Codigo, Mas E Obrigatorio

- Conta Stripe live aprovada.
- Dominio e e-mail autenticado com SPF, DKIM e DMARC.
- Conta de envio de e-mail transacional.
- CNPJ/empresa/processo fiscal, se vender no Brasil.
- Revisao juridica dos textos legais.
- Politica interna de resposta a incidentes.
