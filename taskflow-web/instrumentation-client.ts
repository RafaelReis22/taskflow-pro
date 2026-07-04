import * as Sentry from "@sentry/nextjs";

// DSN vazio desativa o SDK automaticamente — seguro deixar sem configurar
// em dev. Defina NEXT_PUBLIC_SENTRY_DSN em produção pra ativar de verdade.
Sentry.init({
  dsn: process.env.NEXT_PUBLIC_SENTRY_DSN,
  environment: process.env.NODE_ENV,
  tracesSampleRate: 0.1,
  replaysSessionSampleRate: 0,
  replaysOnErrorSampleRate: 0,
});

export const onRouterTransitionStart = Sentry.captureRouterTransitionStart;
