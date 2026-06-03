import Link from "next/link";
import type { Metadata } from "next";
import {
  CheckCircle2,
  Kanban,
  Users,
  Bell,
  Shield,
  Zap,
  Globe,
  ArrowRight,
  BarChart3,
  FileText,
  Webhook,
} from "lucide-react";

export const metadata: Metadata = {
  title: "TaskFlow Pro — Gestão de Projetos Enterprise",
  description:
    "Plataforma SaaS de gerenciamento de projetos para equipes modernas. Kanban, notificações em tempo real, webhooks, exportações e controle de acesso por organização.",
  robots: { index: true, follow: true },
};

const PLANS = [
  {
    name: "Gratuito",
    price: "R$ 0",
    period: "/mês",
    description: "Para projetos pessoais e pequenas equipes.",
    limits: "3 membros · 5 projetos · 100 MB",
    features: [
      "Kanban ilimitado",
      "Notificações em tempo real",
      "Exportação básica (JSON)",
      "Suporte via comunidade",
    ],
    cta: "Começar grátis",
    href: "/auth/register",
    highlight: false,
  },
  {
    name: "Pro",
    price: "R$ 79",
    period: "/mês por organização",
    description: "Para equipes em crescimento que precisam de mais.",
    limits: "20 membros · 50 projetos · 5 GB",
    features: [
      "Tudo do plano Gratuito",
      "Webhooks personalizados",
      "Exportação PDF e CSV",
      "Controle de roles (Admin/Member)",
      "Suporte prioritário",
    ],
    cta: "Assinar Pro",
    href: "/auth/register?plan=pro",
    highlight: true,
  },
  {
    name: "Business",
    price: "R$ 199",
    period: "/mês por organização",
    description: "Para empresas com requisitos avançados.",
    limits: "Membros ilimitados · Projetos ilimitados · 50 GB",
    features: [
      "Tudo do plano Pro",
      "Row Level Security (PostgreSQL)",
      "Exportação e anonimização LGPD",
      "Observabilidade (OpenTelemetry)",
      "SLA e suporte dedicado",
    ],
    cta: "Assinar Business",
    href: "/auth/register?plan=business",
    highlight: false,
  },
];

const FEATURES = [
  {
    icon: Kanban,
    title: "Kanban drag-and-drop",
    description:
      "Visualize e mova tarefas entre colunas (A Fazer → Em Andamento → Em Revisão → Concluído) com drag-and-drop fluido.",
  },
  {
    icon: Users,
    title: "Multi-tenancy por organização",
    description:
      "Crie organizações isoladas, convide membros por e-mail e defina papéis (Owner, Admin, Member) com controle granular.",
  },
  {
    icon: Bell,
    title: "Notificações em tempo real",
    description:
      "Receba alertas de atribuições, comentários e mudanças de status instantaneamente, sem precisar recarregar a página.",
  },
  {
    icon: Webhook,
    title: "Webhooks configuráveis",
    description:
      "Integre com qualquer sistema externo enviando eventos em tempo real para URLs personalizadas com payload JSON.",
  },
  {
    icon: FileText,
    title: "Exportações (JSON, CSV, PDF)",
    description:
      "Exporte dados de projetos, tarefas e relatórios nos formatos que sua equipe precisa, com agendamento automático.",
  },
  {
    icon: Shield,
    title: "Segurança Enterprise",
    description:
      "Row Level Security no PostgreSQL, cookies HttpOnly, Rate Limiting por IP, LGPD (exportação e anonimização de dados).",
  },
  {
    icon: BarChart3,
    title: "Observabilidade",
    description:
      "OpenTelemetry + Prometheus + Grafana + Jaeger integrados. Monitore latência, erros e uso em tempo real.",
  },
  {
    icon: Globe,
    title: "Anexos com S3/R2",
    description:
      "Faça upload de arquivos diretamente às tarefas. Compatível com AWS S3, Cloudflare R2 e MinIO.",
  },
];

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      {/* Nav */}
      <header className="sticky top-0 z-50 border-b border-slate-800 bg-slate-950/80 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-2">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500">
              <Zap className="h-4 w-4 text-white" />
            </div>
            <span className="text-lg font-bold tracking-tight">TaskFlow Pro</span>
          </div>
          <nav className="hidden items-center gap-8 text-sm text-slate-400 md:flex">
            <a href="#features" className="transition hover:text-slate-100">
              Funcionalidades
            </a>
            <a href="#pricing" className="transition hover:text-slate-100">
              Preços
            </a>
          </nav>
          <div className="flex items-center gap-3">
            <Link
              href="/auth/login"
              className="text-sm text-slate-400 transition hover:text-slate-100"
            >
              Entrar
            </Link>
            <Link
              href="/auth/register"
              className="rounded-lg bg-indigo-500 px-4 py-2 text-sm font-semibold text-white transition hover:bg-indigo-400"
            >
              Começar grátis
            </Link>
          </div>
        </div>
      </header>

      <main>
        {/* Hero */}
        <section className="relative overflow-hidden px-6 py-24 text-center md:py-36">
          <div
            className="pointer-events-none absolute inset-0"
            aria-hidden="true"
            style={{
              background:
                "radial-gradient(ellipse 80% 50% at 50% -10%, oklch(56% 0.22 250 / 0.25), transparent)",
            }}
          />
          <div className="relative mx-auto max-w-4xl">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-indigo-500/30 bg-indigo-500/10 px-4 py-1.5 text-sm font-medium text-indigo-300">
              <Zap className="h-3.5 w-3.5" />
              Plataforma SaaS Enterprise · Multi-tenancy · LGPD
            </div>
            <h1 className="mb-6 text-5xl font-extrabold leading-tight tracking-tight md:text-7xl">
              Gestão de projetos
              <br />
              <span className="bg-gradient-to-r from-indigo-400 to-violet-400 bg-clip-text text-transparent">
                feita do jeito certo.
              </span>
            </h1>
            <p className="mx-auto mb-10 max-w-2xl text-lg leading-relaxed text-slate-400 md:text-xl">
              TaskFlow Pro é uma plataforma de gerenciamento de projetos com
              Kanban drag-and-drop, notificações em tempo real, webhooks,
              controle de acesso por organização e conformidade LGPD.
            </p>
            <div className="flex flex-col items-center gap-4 sm:flex-row sm:justify-center">
              <Link
                href="/auth/register"
                className="group inline-flex items-center gap-2 rounded-xl bg-indigo-500 px-8 py-4 text-base font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400"
              >
                Começar grátis
                <ArrowRight className="h-4 w-4 transition group-hover:translate-x-0.5" />
              </Link>
              <Link
                href="/auth/login"
                className="rounded-xl border border-slate-700 px-8 py-4 text-base font-semibold text-slate-300 transition hover:border-slate-600 hover:text-slate-100"
              >
                Já tenho conta
              </Link>
            </div>
            <p className="mt-6 text-sm text-slate-500">
              Plano gratuito para sempre · Sem cartão de crédito
            </p>
          </div>
        </section>

        {/* Social proof strip */}
        <section className="border-y border-slate-800 bg-slate-900/50 px-6 py-6">
          <div className="mx-auto flex max-w-4xl flex-wrap items-center justify-center gap-6 text-sm text-slate-500">
            {[
              "✓ Multi-tenancy com Row Level Security",
              "✓ Autenticação via cookies HttpOnly",
              "✓ Rate limiting por IP",
              "✓ LGPD Art. 18 — exportação e exclusão",
              "✓ CI/CD com 80% de cobertura",
            ].map((item) => (
              <span key={item} className="flex items-center gap-1.5">
                {item}
              </span>
            ))}
          </div>
        </section>

        {/* Features */}
        <section id="features" className="px-6 py-24">
          <div className="mx-auto max-w-6xl">
            <div className="mb-16 text-center">
              <h2 className="mb-4 text-3xl font-bold md:text-4xl">
                Tudo que sua equipe precisa
              </h2>
              <p className="mx-auto max-w-xl text-slate-400">
                Do Kanban à observabilidade, TaskFlow Pro cobre o ciclo completo
                de gestão de projetos com segurança enterprise.
              </p>
            </div>
            <div className="grid gap-6 md:grid-cols-2 lg:grid-cols-4">
              {FEATURES.map(({ icon: Icon, title, description }) => (
                <article
                  key={title}
                  className="group rounded-xl border border-slate-800 bg-slate-900 p-6 transition hover:border-indigo-500/50 hover:bg-slate-900/80"
                >
                  <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-indigo-500/10 text-indigo-400 transition group-hover:bg-indigo-500/20">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mb-2 font-semibold text-slate-100">{title}</h3>
                  <p className="text-sm leading-relaxed text-slate-400">{description}</p>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* Pricing */}
        <section id="pricing" className="px-6 py-24">
          <div className="mx-auto max-w-6xl">
            <div className="mb-16 text-center">
              <h2 className="mb-4 text-3xl font-bold md:text-4xl">
                Preços simples e transparentes
              </h2>
              <p className="text-slate-400">
                Comece grátis. Faça upgrade quando precisar. Cancele quando quiser.
              </p>
            </div>
            <div className="grid gap-8 md:grid-cols-3">
              {PLANS.map((plan) => (
                <article
                  key={plan.name}
                  className={`relative flex flex-col rounded-2xl border p-8 ${
                    plan.highlight
                      ? "border-indigo-500 bg-indigo-500/5 shadow-xl shadow-indigo-500/10"
                      : "border-slate-800 bg-slate-900"
                  }`}
                >
                  {plan.highlight && (
                    <div className="absolute -top-3.5 left-1/2 -translate-x-1/2">
                      <span className="rounded-full bg-indigo-500 px-3 py-1 text-xs font-semibold text-white">
                        Mais popular
                      </span>
                    </div>
                  )}
                  <div className="mb-6">
                    <h3 className="mb-1 text-lg font-bold">{plan.name}</h3>
                    <p className="mb-4 text-sm text-slate-400">{plan.description}</p>
                    <div className="flex items-baseline gap-1">
                      <span className="text-4xl font-extrabold">{plan.price}</span>
                      <span className="text-sm text-slate-400">{plan.period}</span>
                    </div>
                    <p className="mt-2 text-xs text-slate-500">{plan.limits}</p>
                  </div>
                  <ul className="mb-8 flex flex-col gap-3 text-sm">
                    {plan.features.map((feature) => (
                      <li key={feature} className="flex items-start gap-2.5">
                        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-indigo-400" />
                        <span className="text-slate-300">{feature}</span>
                      </li>
                    ))}
                  </ul>
                  <Link
                    href={plan.href}
                    className={`mt-auto rounded-xl px-6 py-3 text-center text-sm font-semibold transition ${
                      plan.highlight
                        ? "bg-indigo-500 text-white hover:bg-indigo-400"
                        : "border border-slate-700 text-slate-300 hover:border-slate-600 hover:text-slate-100"
                    }`}
                  >
                    {plan.cta}
                  </Link>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* CTA */}
        <section className="px-6 pb-24">
          <div className="mx-auto max-w-3xl rounded-2xl border border-indigo-500/20 bg-gradient-to-br from-indigo-500/10 to-violet-500/10 p-12 text-center">
            <h2 className="mb-4 text-3xl font-bold">
              Pronto para organizar sua equipe?
            </h2>
            <p className="mb-8 text-slate-400">
              Crie sua conta gratuitamente e comece a gerenciar projetos em minutos.
              Sem cartão de crédito, sem compromisso.
            </p>
            <Link
              href="/auth/register"
              className="inline-flex items-center gap-2 rounded-xl bg-indigo-500 px-8 py-4 text-base font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400"
            >
              Criar conta gratuita
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>
        </section>
      </main>

      <footer className="border-t border-slate-800 px-6 py-8">
        <div className="mx-auto flex max-w-6xl flex-col items-center justify-between gap-4 text-sm text-slate-500 md:flex-row">
          <div className="flex items-center gap-2">
            <div className="flex h-6 w-6 items-center justify-center rounded bg-indigo-500">
              <Zap className="h-3 w-3 text-white" />
            </div>
            <span className="font-medium text-slate-300">TaskFlow Pro</span>
          </div>
          <p>© 2026 TaskFlow Pro. Todos os direitos reservados.</p>
          <div className="flex gap-6">
            <a href="#features" className="transition hover:text-slate-300">
              Funcionalidades
            </a>
            <a href="#pricing" className="transition hover:text-slate-300">
              Preços
            </a>
            <Link href="/changelog" className="transition hover:text-slate-300">
              Changelog
            </Link>
            <Link href="/status" className="transition hover:text-slate-300">
              Status
            </Link>
            <Link href="/terms" className="transition hover:text-slate-300">
              Termos
            </Link>
            <Link href="/privacy" className="transition hover:text-slate-300">
              Privacidade
            </Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
