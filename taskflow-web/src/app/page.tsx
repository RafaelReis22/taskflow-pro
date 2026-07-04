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
  Briefcase,
  Building2,
  Rocket,
  UserPlus,
  FolderPlus,
  Rows3,
} from "lucide-react";
import { Reveal } from "@/components/ui/Reveal";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

export const metadata: Metadata = {
  title: "TaskFlow Pro — Gestão de Projetos Moderna",
  description:
    "Plataforma SaaS de gerenciamento de projetos para equipes modernas. Kanban, colaboração em tempo real, automações, relatórios e segurança enterprise. Comece grátis.",
  openGraph: {
    title: "TaskFlow Pro — Gestão de Projetos Moderna",
    description:
      "Plataforma SaaS de gerenciamento de projetos com Kanban, notificações em tempo real, webhooks e conformidade LGPD.",
    type: "website",
    locale: "pt_BR",
  },
  twitter: {
    card: "summary_large_image",
    title: "TaskFlow Pro — Gestão de Projetos Moderna",
    description: "Plataforma SaaS de gestão de projetos para equipes modernas.",
  },
  robots: { index: true, follow: true },
};

/* ─── Data ─────────────────────────────────────────────────────────────── */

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
      "API Keys com escopos",
      "Suporte prioritário por email",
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
      "SSO OIDC / SAML",
      "MFA obrigatório por org",
      "NFS-e automática",
      "SLA 99,9% e suporte dedicado",
      "Conformidade LGPD total",
    ],
    cta: "Assinar Business",
    href: "/auth/register?plan=business",
    highlight: false,
  },
];

const FEATURES = [
  {
    icon: Kanban,
    title: "Kanban inteligente",
    description:
      "Drag-and-drop fluido entre colunas. Prioridade visual, datas de entrega e responsáveis em cada card.",
    glow: "oklch(65% 0.2 290)",
    tint: "text-violet-600",
    tintBg: "bg-violet-50",
    tintBorder: "border-violet-200 group-hover:border-violet-400",
    big: true,
  },
  {
    icon: Shield,
    title: "Segurança enterprise",
    description:
      "SSO, MFA, Row Level Security no PostgreSQL, cookies HttpOnly, rate limiting e conformidade LGPD.",
    glow: "oklch(65% 0.18 250)",
    tint: "text-indigo-600",
    tintBg: "bg-indigo-50 dark:bg-indigo-500/10",
    tintBorder: "border-indigo-200 dark:border-indigo-500/30 group-hover:border-indigo-400",
  },
  {
    icon: Users,
    title: "Colaboração em tempo real",
    description:
      "Multi-tenancy com organizações isoladas. Convide membros, defina papéis e colabore sem conflitos.",
    glow: "oklch(70% 0.16 200)",
    tint: "text-cyan-600",
    tintBg: "bg-cyan-50",
    tintBorder: "border-cyan-200 group-hover:border-cyan-400",
  },
  {
    icon: Zap,
    title: "Automações",
    description:
      "Webhooks configuráveis para qualquer evento. Integre com Slack, GitHub, Zapier ou seus próprios sistemas.",
    glow: "oklch(75% 0.18 85)",
    tint: "text-amber-600",
    tintBg: "bg-amber-50",
    tintBorder: "border-amber-200 group-hover:border-amber-400",
    mockup: "webhook" as const,
  },
  {
    icon: Bell,
    title: "Notificações inteligentes",
    description:
      "Alertas de atribuições, comentários @menção e mudanças de status. Email e push em tempo real.",
    glow: "oklch(68% 0.19 20)",
    tint: "text-rose-600",
    tintBg: "bg-rose-50",
    tintBorder: "border-rose-200 group-hover:border-rose-400",
  },
  {
    icon: BarChart3,
    title: "Relatórios e analytics",
    description:
      "Dashboards de progresso, velocity e burndown. Exporte em CSV, PDF ou via API REST.",
    glow: "oklch(72% 0.17 155)",
    tint: "text-emerald-600",
    tintBg: "bg-emerald-50",
    tintBorder: "border-emerald-200 group-hover:border-emerald-400",
  },
];

const AUDIENCES = [
  {
    icon: Briefcase,
    title: "Freelancers",
    description: "Organize projetos de clientes separadamente, com convites e visibilidade sob controle.",
  },
  {
    icon: Rocket,
    title: "Agências",
    description: "Um workspace por organização, permissões por projeto e exportação de dados quando o contrato acaba.",
  },
  {
    icon: Building2,
    title: "Equipes pequenas",
    description: "Kanban, comentários e notificações em tempo real sem a complexidade de ferramentas enterprise.",
  },
];

const HOW_IT_WORKS = [
  {
    step: "01",
    icon: UserPlus,
    title: "Crie sua conta",
    description: "Cadastro em menos de 1 minuto. Sem cartão de crédito, sem formulário longo.",
  },
  {
    step: "02",
    icon: FolderPlus,
    title: "Configure sua organização",
    description: "Convide seu time, defina papéis e crie seu primeiro projeto — o onboarding guia cada passo.",
  },
  {
    step: "03",
    icon: Rows3,
    title: "Comece a entregar",
    description: "Kanban, notificações e automações já ativos desde o primeiro dia, no plano gratuito.",
  },
];

// Duplicada explicitamente (sufixo -2) em vez de gerada com .flatMap, pra
// manter chaves estáveis por item sem precisar de índice ou Math.random() —
// o marquee CSS translada -50%, então as duas metades precisam ter a mesma
// largura de conteúdo pro loop ficar sem costura.
const TRUST_MARQUEE_BASE = [
  "Row Level Security no PostgreSQL",
  "Cookies HttpOnly",
  "Rate limiting",
  "SSO OIDC / SAML",
  "Conformidade LGPD",
  "Webhooks assinados",
  "MFA obrigatório",
];
const TRUST_MARQUEE = [
  ...TRUST_MARQUEE_BASE.map((label) => ({ key: `${label}-1`, label })),
  ...TRUST_MARQUEE_BASE.map((label) => ({ key: `${label}-2`, label })),
];

/* ─── Kanban mockup ────────────────────────────────────────────────────── */

function KanbanMockup() {
  const columns = [
    {
      label: "A Fazer",
      color: "text-slate-500 dark:text-slate-400",
      cards: [
        { title: "Redesign onboarding", tag: "Design", tagColor: "bg-violet-100 text-violet-700" },
        { title: "API de pagamentos", tag: "Backend", tagColor: "bg-indigo-100 text-indigo-700" },
      ],
    },
    {
      label: "Em Andamento",
      color: "text-blue-600",
      cards: [
        { title: "Integração Stripe", tag: "Backend", tagColor: "bg-indigo-100 text-indigo-700" },
        { title: "Dashboard métricas", tag: "Frontend", tagColor: "bg-cyan-100 text-cyan-700" },
        { title: "Testes de carga", tag: "QA", tagColor: "bg-amber-100 text-amber-700" },
      ],
    },
    {
      label: "Em Revisão",
      color: "text-amber-600",
      cards: [
        { title: "Autenticação MFA", tag: "Security", tagColor: "bg-red-100 text-red-700" },
      ],
    },
    {
      label: "Concluído",
      color: "text-emerald-600",
      cards: [
        { title: "Deploy infra AWS", tag: "DevOps", tagColor: "bg-emerald-100 text-emerald-700" },
        { title: "Documentação API", tag: "Docs", tagColor: "bg-slate-100 text-slate-600 dark:text-slate-400" },
      ],
    },
  ];

  return (
    <div className="relative mx-auto mt-16 max-w-5xl overflow-hidden rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 shadow-2xl shadow-slate-300/40">
      {/* Window chrome */}
      <div className="flex items-center gap-2 border-b border-slate-100 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 px-5 py-3">
        <div className="h-3 w-3 rounded-full bg-red-400" />
        <div className="h-3 w-3 rounded-full bg-amber-400" />
        <div className="h-3 w-3 rounded-full bg-emerald-400" />
        <div className="mx-auto h-5 w-48 rounded bg-slate-200 dark:bg-slate-700" />
      </div>
      {/* App toolbar */}
      <div className="flex items-center justify-between border-b border-slate-100 dark:border-slate-800 px-5 py-2.5">
        <div className="flex items-center gap-3">
          <div className="h-4 w-4 rounded bg-indigo-200 dark:bg-indigo-500/40" />
          <div className="h-3 w-28 rounded bg-slate-200 dark:bg-slate-700" />
        </div>
        <div className="flex gap-2">
          <div className="h-6 w-16 rounded-md bg-slate-100 dark:bg-slate-800" />
          <div className="h-6 w-20 rounded-md bg-indigo-500/80" />
        </div>
      </div>
      {/* Columns */}
      <div className="grid grid-cols-4 gap-3 bg-slate-50/60 dark:bg-slate-900/60 p-4">
        {columns.map((col) => (
          <div key={col.label} className="flex flex-col gap-2">
            <div className="flex items-center justify-between px-1">
              <span className={`text-xs font-semibold ${col.color}`}>{col.label}</span>
              <span className="text-xs text-slate-400 dark:text-slate-500">{col.cards.length}</span>
            </div>
            <div className="flex flex-col gap-2">
              {col.cards.map((card) => (
                <div
                  key={card.title}
                  className="rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 p-3 shadow-sm transition-transform hover:-translate-y-0.5 hover:shadow-md"
                >
                  <p className="mb-2 text-xs font-medium leading-tight text-slate-700 dark:text-slate-300">{card.title}</p>
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-medium ${card.tagColor}`}>
                    {card.tag}
                  </span>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

/* ─── Page ──────────────────────────────────────────────────────────────── */

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-white dark:bg-slate-950 text-slate-900 dark:text-white">

      {/* ── Nav ── */}
      <header className="sticky top-0 z-50 border-b border-slate-200/80 dark:border-slate-800/80 bg-white/85 dark:bg-slate-950/85 backdrop-blur-xl">
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500 shadow-lg shadow-indigo-500/25">
              <Zap className="h-4 w-4 text-white" />
            </div>
            <span className="text-lg font-bold tracking-tight text-slate-900 dark:text-white">TaskFlow Pro</span>
          </div>

          <nav className="hidden items-center gap-8 text-sm text-slate-500 dark:text-slate-400 md:flex">
            <Link href="#features" className="transition-colors hover:text-slate-900 dark:text-white">Recursos</Link>
            <Link href="#pricing" className="transition-colors hover:text-slate-900 dark:text-white">Preços</Link>
            <Link href="/changelog" className="transition-colors hover:text-slate-900 dark:text-white">Changelog</Link>
            <Link href="/status" className="transition-colors hover:text-slate-900 dark:text-white">Status</Link>
          </nav>

          <div className="flex items-center gap-3">
            <ThemeToggle />
            <Link
              href="/auth/login"
              className="hidden text-sm text-slate-500 dark:text-slate-400 transition-colors hover:text-slate-900 dark:text-white sm:block"
            >
              Entrar
            </Link>
            <Link
              href="/auth/register"
              className="rounded-lg bg-indigo-500 px-4 py-2 text-sm font-semibold text-white shadow-lg shadow-indigo-500/20 transition hover:bg-indigo-400 hover:shadow-indigo-400/30"
            >
              Começar grátis
            </Link>
          </div>
        </div>
      </header>

      <main>

        {/* ── Hero ── */}
        <section className="relative overflow-hidden px-6 pb-24 pt-20 md:pt-28">
          {/* Malha de gradiente — blobs bem maiores, mais saturados e com
              trajetória mais ampla que a v1, pra ter presença de verdade em
              vez de um degradê quase estático de fundo. */}
          <div
            className="animate-aurora pointer-events-none absolute -top-32 -left-20 h-[42rem] w-[42rem] rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(68% 0.21 265 / 0.55), transparent 70%)" }}
          />
          <div
            className="animate-aurora-delay pointer-events-none absolute -top-16 right-[-8rem] h-[38rem] w-[38rem] rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(72% 0.2 320 / 0.45), transparent 70%)" }}
          />
          <div
            className="animate-aurora-slow pointer-events-none absolute top-40 left-1/3 h-[30rem] w-[30rem] rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(76% 0.17 190 / 0.32), transparent 70%)" }}
          />
          <div
            className="animate-aurora-delay pointer-events-none absolute top-10 right-1/4 h-[26rem] w-[26rem] rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(80% 0.19 55 / 0.28), transparent 70%)", animationDuration: "17s" }}
          />
          <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.18] mix-blend-overlay" aria-hidden="true" />
          <div
            className="pointer-events-none absolute inset-0 opacity-[0.035]"
            aria-hidden="true"
            style={{
              backgroundImage:
                "linear-gradient(#0f172a 1px, transparent 1px), linear-gradient(90deg, #0f172a 1px, transparent 1px)",
              backgroundSize: "60px 60px",
            }}
          />

          {/* Layout assimétrico: texto ancorado à esquerda, mockup grande
              quebrando a coluna à direita — em vez de tudo centralizado. */}
          <div className="relative mx-auto grid max-w-7xl items-center gap-8 lg:grid-cols-[1.05fr_0.95fr] lg:gap-4">
            <Reveal className="relative z-10">
              <div className="mb-7 inline-flex items-center gap-2 rounded-full border border-indigo-200 dark:border-indigo-500/30 bg-indigo-50 dark:bg-indigo-500/10 px-4 py-1.5 text-sm font-medium text-indigo-600">
                <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-indigo-500" />
                Novo · SSO, MFA e NFS-e automática já disponíveis
              </div>

              <h1
                className="mb-7 font-extrabold leading-[0.98] tracking-tighter text-slate-900 dark:text-white"
                style={{ fontSize: "clamp(3.25rem, 4vw + 2.5rem, 7.5rem)" }}
              >
                Projetos
                <br />
                <span
                  className="animate-gradient-text"
                  style={{
                    backgroundImage:
                      "linear-gradient(90deg, oklch(58% 0.22 265), oklch(62% 0.24 320), oklch(66% 0.2 30), oklch(58% 0.22 265))",
                    WebkitBackgroundClip: "text",
                    WebkitTextFillColor: "transparent",
                    backgroundClip: "text",
                  }}
                >
                  viram resultado.
                </span>
              </h1>

              <p
                className="mb-10 max-w-xl leading-relaxed text-slate-600 dark:text-slate-400"
                style={{ fontSize: "clamp(1.05rem, 0.9vw + 0.7rem, 1.375rem)" }}
              >
                TaskFlow Pro é a plataforma de gestão de projetos para equipes que
                levam entrega a sério. Kanban inteligente, colaboração em tempo real,
                automações e segurança enterprise — tudo em um só lugar.
              </p>

              <div className="flex flex-col items-start gap-4 sm:flex-row sm:items-center">
                <Link
                  href="/auth/register"
                  className="group inline-flex items-center gap-2.5 rounded-xl bg-indigo-500 px-8 py-4 text-base font-semibold text-white shadow-xl shadow-indigo-500/20 transition-all duration-300 hover:scale-[1.03] hover:bg-indigo-400 hover:shadow-2xl hover:shadow-indigo-400/30"
                >
                  Começar grátis
                  <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
                </Link>
                <Link
                  href="/auth/login"
                  className="inline-flex items-center gap-2 rounded-xl border border-slate-300 dark:border-slate-700 px-8 py-4 text-base font-semibold text-slate-700 dark:text-slate-300 transition-all duration-300 hover:scale-[1.03] hover:border-slate-400 hover:text-slate-900 dark:text-white"
                >
                  Ver demonstração
                </Link>
              </div>

              <p className="mt-5 text-sm text-slate-500 dark:text-slate-400">
                Plano gratuito para sempre · Sem cartão de crédito · Setup em 2 minutos
              </p>
            </Reveal>

            {/* Mockup grande, girado e flutuando — quebra a borda da coluna
                de propósito pra criar profundidade/assimetria em telas
                largas, em vez de ficar contido dentro de uma grade limpa. */}
            <Reveal delay={0.2} className="relative lg:-mr-16 xl:-mr-28">
              <div className="animate-float-big origin-center">
                <KanbanMockup />
              </div>
            </Reveal>
          </div>

          {/* Faixa de confiança em marquee — movimento contínuo e visível,
              reforça "muita coisa acontecendo" sem depender só dos blobs. */}
          <Reveal delay={0.35} className="relative mt-20 overflow-hidden">
            <div
              className="pointer-events-none absolute inset-y-0 left-0 z-10 w-24 bg-gradient-to-r from-white dark:from-slate-950 to-transparent"
              aria-hidden="true"
            />
            <div
              className="pointer-events-none absolute inset-y-0 right-0 z-10 w-24 bg-gradient-to-l from-white dark:from-slate-950 to-transparent"
              aria-hidden="true"
            />
            <div className="animate-marquee flex w-max gap-14 whitespace-nowrap opacity-70">
              {TRUST_MARQUEE.map(({ key, label }) => (
                <span
                  key={key}
                  className="text-sm font-medium tracking-wide text-slate-400 dark:text-slate-600"
                >
                  {label}
                </span>
              ))}
            </div>
          </Reveal>
        </section>

        {/* ── Para quem é ── */}
        <section className="relative overflow-hidden border-y border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-900/60 px-6 py-20">
          <div
            className="pointer-events-none absolute inset-0"
            aria-hidden="true"
            style={{
              background: "radial-gradient(ellipse 50% 50% at 50% 0%, oklch(70% 0.14 265 / 0.12), transparent)",
            }}
          />
          <div className="relative mx-auto max-w-5xl">
            <Reveal>
              <p className="mb-10 text-center text-sm font-semibold uppercase tracking-widest text-indigo-500">
                Feito para quem organiza projetos de verdade
              </p>
            </Reveal>
            <div className="grid gap-5 sm:grid-cols-3">
              {AUDIENCES.map(({ icon: Icon, title, description }, i) => (
                <Reveal key={title} delay={i * 0.1}>
                  <div className="group relative overflow-hidden rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 p-7 text-center shadow-sm transition-all duration-300 hover:-translate-y-1 hover:border-indigo-300 hover:shadow-lg">
                    <div
                      className="pointer-events-none absolute left-1/2 top-0 h-24 w-24 -translate-x-1/2 -translate-y-1/2 rounded-full opacity-0 blur-2xl transition-opacity duration-500 group-hover:opacity-40"
                      style={{ background: "oklch(70% 0.14 275)" }}
                      aria-hidden="true"
                    />
                    <div className="relative mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-2xl border border-indigo-200 dark:border-indigo-500/30 bg-indigo-50 dark:bg-indigo-500/10 text-indigo-600">
                      <Icon className="h-5 w-5" />
                    </div>
                    <p className="relative mb-1.5 text-sm font-semibold text-slate-900 dark:text-white">{title}</p>
                    <p className="relative text-xs leading-relaxed text-slate-500 dark:text-slate-400">{description}</p>
                  </div>
                </Reveal>
              ))}
            </div>
          </div>
        </section>

        {/* ── Como funciona ── */}
        <section className="px-6 py-28">
          <div className="mx-auto max-w-5xl">
            <Reveal className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-500">Como funciona</p>
              <h2
                className="mb-4 font-bold text-slate-900 dark:text-white"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Do cadastro à primeira entrega em minutos
              </h2>
            </Reveal>

            <div className="relative grid gap-6 sm:grid-cols-3">
              {/* Linha conectora entre os passos (apenas desktop) */}
              <div
                className="pointer-events-none absolute left-0 right-0 top-8 hidden h-px sm:block"
                style={{ background: "linear-gradient(90deg, transparent, oklch(60% 0.18 265 / 0.35), transparent)" }}
                aria-hidden="true"
              />

              {HOW_IT_WORKS.map(({ step, icon: Icon, title, description }, i) => (
                <Reveal key={step} delay={i * 0.15} className="relative">
                  <div className="group flex h-full flex-col rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 p-6 text-center transition-all duration-300 hover:-translate-y-1 hover:shadow-lg">
                    <div className="relative mx-auto mb-5 flex h-16 w-16 items-center justify-center rounded-2xl border border-indigo-200 dark:border-indigo-500/30 bg-white dark:bg-slate-950 text-indigo-600 shadow-lg shadow-indigo-500/10">
                      <div
                        className="absolute inset-0 rounded-2xl opacity-25 blur-lg"
                        style={{ background: "oklch(65% 0.18 265)" }}
                        aria-hidden="true"
                      />
                      <Icon className="relative h-6 w-6" />
                      <span className="absolute -right-2 -top-2 flex h-6 w-6 items-center justify-center rounded-full bg-indigo-500 text-[10px] font-bold text-white shadow-md">
                        {step}
                      </span>
                    </div>
                    <h3 className="mb-2 font-semibold text-slate-900 dark:text-white">{title}</h3>
                    <p className="mx-auto mb-5 max-w-xs text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                      {description}
                    </p>

                    {/* Mini mockup do produto — mesmo princípio do card de
                        webhook nas features: mostrar a etapa de verdade em
                        vez de só descrever com texto. */}
                    <div className="mt-auto overflow-hidden rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900">
                      {step === "01" && (
                        <div className="space-y-2.5 p-4">
                          <div className="flex items-center gap-2 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 px-3 py-2">
                            <div className="h-2.5 w-2.5 rounded-full bg-slate-300 dark:bg-slate-700" />
                            <div className="h-2 w-24 rounded bg-slate-200 dark:bg-slate-700" />
                          </div>
                          <div className="flex items-center justify-between rounded-lg bg-indigo-500 px-3 py-2">
                            <div className="h-2 w-16 rounded bg-white/70" />
                            <CheckCircle2 className="h-3.5 w-3.5 text-white" />
                          </div>
                        </div>
                      )}
                      {step === "02" && (
                        <div className="space-y-2 p-4">
                          {["Ana Souza", "Bruno Lima", "+ Convidar"].map((name, idx) => (
                            <div
                              key={name}
                              className={`flex items-center gap-2 rounded-lg px-3 py-1.5 ${
                                idx === 2
                                  ? "border border-dashed border-indigo-300 dark:border-indigo-500/40"
                                  : "bg-white dark:bg-slate-950 border border-slate-200 dark:border-slate-800"
                              }`}
                            >
                              <div
                                className={`h-5 w-5 shrink-0 rounded-full ${
                                  idx === 2 ? "bg-indigo-100 dark:bg-indigo-500/20" : "bg-violet-200 dark:bg-violet-500/30"
                                }`}
                              />
                              <span className={`text-[11px] font-medium ${idx === 2 ? "text-indigo-500" : "text-slate-600 dark:text-slate-400"}`}>
                                {name}
                              </span>
                            </div>
                          ))}
                        </div>
                      )}
                      {step === "03" && (
                        <div className="grid grid-cols-3 gap-2 p-4">
                          {["A Fazer", "Fazendo", "Feito"].map((col, idx) => (
                            <div key={col} className="space-y-1.5">
                              <span className="text-[9px] font-semibold text-slate-400">{col}</span>
                              <div className={`h-8 rounded-md ${idx === 2 ? "bg-emerald-200 dark:bg-emerald-500/25" : "bg-white dark:bg-slate-950 border border-slate-200 dark:border-slate-800"}`} />
                              {idx !== 1 && <div className="h-8 rounded-md bg-white dark:bg-slate-950 border border-slate-200 dark:border-slate-800" />}
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>
                </Reveal>
              ))}
            </div>
          </div>
        </section>

        {/* ── Features ── */}
        <section id="features" className="bg-slate-50/60 dark:bg-slate-900/60 px-6 py-28">
          <div className="mx-auto max-w-6xl">
            <Reveal className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-500">Funcionalidades</p>
              <h2
                className="mb-4 font-bold text-slate-900 dark:text-white"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Tudo que sua equipe precisa
              </h2>
              <p className="mx-auto max-w-xl text-slate-600 dark:text-slate-400">
                Do Kanban ao compliance LGPD, TaskFlow Pro cobre o ciclo completo
                de gestão de projetos com segurança de nível enterprise.
              </p>
            </Reveal>

            <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3 lg:auto-rows-[1fr]">
              {FEATURES.map(({ icon: Icon, title, description, glow, tint, tintBg, tintBorder, big, mockup }, i) => (
                <Reveal key={title} delay={(i % 3) * 0.1} className={big ? "lg:col-span-2 lg:row-span-2" : ""}>
                  <article
                    className={`group relative flex h-full flex-col overflow-hidden rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 p-7 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:shadow-lg ${
                      big ? "lg:p-9" : ""
                    }`}
                  >
                    {/* Glow orb — soft colored light bleeding from a top corner */}
                    <div
                      className="pointer-events-none absolute -right-10 -top-10 h-40 w-40 rounded-full opacity-0 blur-2xl transition-opacity duration-500 group-hover:opacity-30"
                      style={{ background: glow }}
                      aria-hidden="true"
                    />
                    <div
                      className="pointer-events-none absolute -right-10 -top-10 h-40 w-40 rounded-full opacity-[0.08] blur-2xl"
                      style={{ background: glow }}
                      aria-hidden="true"
                    />

                    <div className="relative">
                      <div
                        className={`relative mb-5 flex items-center justify-center rounded-2xl border ${tintBorder} ${tintBg} ${tint} transition-colors ${
                          big ? "h-16 w-16" : "h-12 w-12"
                        }`}
                        aria-hidden="true"
                      >
                        <Icon className={big ? "relative h-7 w-7" : "relative h-5 w-5"} />
                      </div>
                      <h3 className={`mb-2 font-semibold text-slate-900 dark:text-white ${big ? "text-xl" : "text-base"}`}>
                        {title}
                      </h3>
                      <p className={`leading-relaxed text-slate-600 dark:text-slate-400 ${big ? "max-w-sm text-sm" : "text-sm"}`}>
                        {description}
                      </p>

                      {big && (
                        <div className="mt-6 flex items-center gap-2 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 px-4 py-3">
                          <div className="flex h-6 w-6 items-center justify-center rounded-full bg-violet-100">
                            <CheckCircle2 className="h-3.5 w-3.5 text-violet-600" />
                          </div>
                          <span className="text-xs font-medium text-slate-600 dark:text-slate-400">
                            Disponível em todos os planos, inclusive o gratuito
                          </span>
                        </div>
                      )}

                      {mockup === "webhook" && (
                        <div className="mt-5 overflow-hidden rounded-xl border border-slate-800 bg-slate-950 shadow-sm">
                          <div className="flex items-center gap-1.5 border-b border-slate-800 px-3 py-2">
                            <span className="h-2 w-2 rounded-full bg-red-500/70" />
                            <span className="h-2 w-2 rounded-full bg-amber-500/70" />
                            <span className="h-2 w-2 rounded-full bg-emerald-500/70" />
                            <span className="ml-2 text-[10px] font-medium text-slate-500">POST /webhooks/task.status_changed</span>
                          </div>
                          <pre className="overflow-x-auto px-3.5 py-3 text-[11px] leading-relaxed">
                            <code>
                              <span className="text-slate-500">{"{"}</span>{"\n"}
                              {"  "}<span className="text-cyan-400">&quot;event&quot;</span><span className="text-slate-500">:</span> <span className="text-amber-300">&quot;task.status_changed&quot;</span><span className="text-slate-500">,</span>{"\n"}
                              {"  "}<span className="text-cyan-400">&quot;task_id&quot;</span><span className="text-slate-500">:</span> <span className="text-amber-300">&quot;9f2a...e71c&quot;</span><span className="text-slate-500">,</span>{"\n"}
                              {"  "}<span className="text-cyan-400">&quot;status&quot;</span><span className="text-slate-500">:</span> <span className="text-emerald-400">&quot;done&quot;</span>{"\n"}
                              <span className="text-slate-500">{"}"}</span>
                            </code>
                          </pre>
                        </div>
                      )}
                    </div>
                  </article>
                </Reveal>
              ))}
            </div>
          </div>
        </section>

        {/* ── Pricing ── */}
        <section id="pricing" className="px-6 py-28">
          <div className="mx-auto max-w-6xl">
            <Reveal className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-500">Preços</p>
              <h2
                className="mb-4 font-bold text-slate-900 dark:text-white"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Simples e transparente
              </h2>
              <p className="text-slate-600 dark:text-slate-400">
                Comece grátis. Faça upgrade quando precisar. Cancele quando quiser.
              </p>
            </Reveal>

            <div className="grid gap-6 md:grid-cols-3">
              {PLANS.map((plan, i) => (
                <Reveal
                  key={plan.name}
                  delay={i * 0.1}
                  className={plan.highlight ? "md:-mt-3 rounded-2xl p-[1.5px] animate-gradient-text" : ""}
                  style={
                    plan.highlight
                      ? {
                          backgroundImage:
                            "linear-gradient(115deg, oklch(65% 0.19 265), oklch(68% 0.18 320), oklch(70% 0.16 200), oklch(65% 0.19 265))",
                          backgroundSize: "300% auto",
                        }
                      : undefined
                  }
                >
                  <article
                    className={`relative flex h-full flex-col rounded-[calc(1rem-1.5px)] border p-8 transition-all duration-300 hover:-translate-y-1 ${
                      plan.highlight
                        ? "border-transparent bg-white dark:bg-slate-950 shadow-2xl shadow-indigo-500/15"
                        : "rounded-2xl border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950 shadow-sm hover:border-slate-300 dark:border-slate-700 hover:shadow-md"
                    }`}
                  >
                    {plan.highlight && (
                      <div className="absolute -top-4 left-1/2 -translate-x-1/2">
                        <span className="rounded-full bg-indigo-500 px-4 py-1.5 text-xs font-bold text-white shadow-lg shadow-indigo-500/30">
                          Mais popular
                        </span>
                      </div>
                    )}

                    <div className="mb-7">
                      <h3 className="mb-1 text-lg font-bold text-slate-900 dark:text-white">{plan.name}</h3>
                      <p className="mb-5 text-sm text-slate-500 dark:text-slate-400">{plan.description}</p>
                      <div className="flex items-baseline gap-1.5">
                        <span className="text-4xl font-extrabold tabular-nums text-slate-900 dark:text-white">
                          {plan.price}
                        </span>
                        <span className="text-sm text-slate-500 dark:text-slate-400">{plan.period}</span>
                      </div>
                      <p className="mt-2 text-xs text-slate-400 dark:text-slate-500">{plan.limits}</p>
                    </div>

                    <ul className="mb-8 flex flex-col gap-3 text-sm">
                      {plan.features.map((feature) => (
                        <li key={feature} className="flex items-start gap-2.5">
                          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-indigo-500" />
                          <span className="text-slate-600 dark:text-slate-400">{feature}</span>
                        </li>
                      ))}
                    </ul>

                    <Link
                      href={plan.href}
                      className={`mt-auto rounded-xl px-6 py-3.5 text-center text-sm font-semibold transition-all duration-300 hover:scale-[1.02] ${
                        plan.highlight
                          ? "bg-indigo-500 text-white shadow-lg shadow-indigo-500/25 hover:bg-indigo-400"
                          : "border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-300 hover:border-slate-400 hover:text-slate-900 dark:text-white"
                      }`}
                    >
                      {plan.cta}
                    </Link>
                  </article>
                </Reveal>
              ))}
            </div>

            <p className="mt-8 text-center text-sm text-slate-500 dark:text-slate-400">
              Precisa de um plano customizado?{" "}
              <Link href="/auth/register" className="text-indigo-600 transition hover:text-indigo-500">
                Fale com nossa equipe
              </Link>
            </p>
          </div>
        </section>

        {/* ── Confiança ── */}
        <section className="border-t border-slate-100 dark:border-slate-800 bg-slate-50/60 dark:bg-slate-900/60 px-6 py-28">
          <Reveal className="mx-auto max-w-4xl text-center">
            <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-500">Confiança</p>
            <h2
              className="mb-6 font-bold text-slate-900 dark:text-white"
              style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
            >
              Construído com segurança de verdade, não com promessas
            </h2>
            <p className="mx-auto mb-10 max-w-2xl text-slate-600 dark:text-slate-400">
              Estamos em fase inicial de lançamento e preferimos não inventar depoimentos ou números.
              O que oferecemos hoje: isolamento de dados testado entre organizações, cookies HttpOnly,
              rate limiting, conformidade LGPD com exportação/anonimização, e um plano gratuito para
              você testar sem compromisso.
            </p>
            <Link
              href="/support"
              className="inline-flex items-center gap-2 text-sm font-semibold text-indigo-600 transition hover:text-indigo-500"
            >
              Veja perguntas frequentes sobre cobrança e segurança
              <ArrowRight className="h-4 w-4" />
            </Link>
          </Reveal>
        </section>

        {/* ── Final CTA ── */}
        <section className="px-6 py-28">
          <Reveal
            className="relative mx-auto max-w-4xl overflow-hidden rounded-3xl border border-indigo-100 dark:border-indigo-500/20 bg-white dark:bg-slate-950 p-14 text-center shadow-xl shadow-indigo-500/5"
          >
            <div
              className="pointer-events-none absolute inset-0 rounded-3xl"
              aria-hidden="true"
              style={{
                background: "linear-gradient(135deg, rgba(99,102,241,0.06), rgba(139,92,246,0.03), transparent)",
              }}
            />
            <div
              className="pointer-events-none absolute inset-0 rounded-3xl"
              aria-hidden="true"
              style={{
                background: "radial-gradient(ellipse 60% 60% at 50% 110%, oklch(65% 0.18 265 / 0.12), transparent)",
              }}
            />
            <div className="relative">
              <h2
                className="mb-4 font-bold text-slate-900 dark:text-white"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.5rem)" }}
              >
                Comece hoje, grátis por 14 dias.
              </h2>
              <p className="mx-auto mb-10 max-w-lg text-slate-600 dark:text-slate-400">
                Sem cartão de crédito. Sem lock-in. Configure em menos de 2 minutos
                e convide seu time hoje mesmo.
              </p>

              <form
                className="mx-auto flex max-w-md flex-col gap-3 sm:flex-row"
                action="/auth/register"
                method="GET"
              >
                <label htmlFor="email-cta" className="sr-only">
                  Seu email profissional
                </label>
                <input
                  id="email-cta"
                  name="email"
                  type="email"
                  placeholder="seu@email.com"
                  className="flex-1 rounded-xl border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-950 px-4 py-3.5 text-sm text-slate-900 dark:text-white outline-none placeholder:text-slate-400 dark:text-slate-500 focus:border-indigo-400 focus:ring-2 focus:ring-indigo-500/20 transition"
                />
                <button
                  type="submit"
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-indigo-500 px-6 py-3.5 text-sm font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400"
                >
                  Começar grátis
                  <ArrowRight className="h-4 w-4" />
                </button>
              </form>

              <p className="mt-5 text-xs text-slate-500 dark:text-slate-400">
                Ao continuar, você concorda com nossos{" "}
                <Link href="/terms" className="text-slate-500 dark:text-slate-400 underline hover:text-slate-700 dark:text-slate-300 transition">
                  Termos de Uso
                </Link>{" "}
                e{" "}
                <Link href="/privacy" className="text-slate-500 dark:text-slate-400 underline hover:text-slate-700 dark:text-slate-300 transition">
                  Política de Privacidade
                </Link>
                .
              </p>
            </div>
          </Reveal>
        </section>

      </main>

      {/* ── Footer ── */}
      <footer className="border-t border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 px-6 py-12">
        <div className="mx-auto max-w-6xl">
          <div className="mb-10 grid gap-8 md:grid-cols-4">
            {/* Brand */}
            <div className="md:col-span-1">
              <div className="mb-4 flex items-center gap-2.5">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500 shadow-lg shadow-indigo-500/25">
                  <Zap className="h-4 w-4 text-white" />
                </div>
                <span className="text-base font-bold text-slate-900 dark:text-white">TaskFlow Pro</span>
              </div>
              <p className="text-sm leading-relaxed text-slate-500 dark:text-slate-400">
                Gestão de projetos moderna para equipes que entregam resultados.
              </p>
            </div>

            {/* Produto */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Produto</p>
              <ul className="flex flex-col gap-2.5">
                {[
                  { label: "Funcionalidades", href: "#features" },
                  { label: "Preços", href: "#pricing" },
                  { label: "Changelog", href: "/changelog" },
                  { label: "Status", href: "/status" },
                ].map(({ label, href }) => (
                  <li key={label}>
                    <Link href={href} className="text-sm text-slate-500 dark:text-slate-400 transition hover:text-slate-900 dark:text-white">
                      {label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Empresa */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Empresa</p>
              <ul className="flex flex-col gap-2.5">
                {[
                  { label: "Termos de Uso", href: "/terms" },
                  { label: "Privacidade (LGPD)", href: "/privacy" },
                  { label: "Reembolso", href: "/refund" },
                  { label: "Suporte", href: "/support" },
                ].map(({ label, href }) => (
                  <li key={label}>
                    <Link href={href} className="text-sm text-slate-500 dark:text-slate-400 transition hover:text-slate-900 dark:text-white">
                      {label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* CTA */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-400 dark:text-slate-500">Começar</p>
              <Link
                href="/auth/register"
                className="inline-flex items-center gap-2 rounded-lg bg-indigo-500 px-4 py-2.5 text-sm font-semibold text-white shadow-md shadow-indigo-500/20 transition hover:bg-indigo-400"
              >
                Criar conta grátis
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
              <p className="mt-3 text-xs text-slate-400 dark:text-slate-500">Sem cartão de crédito.</p>
            </div>
          </div>

          <div className="flex flex-col items-center justify-between gap-4 border-t border-slate-200 dark:border-slate-800 pt-8 md:flex-row">
            <p className="text-xs text-slate-400 dark:text-slate-500">
              © {new Date().getFullYear()} TaskFlow Pro. Todos os direitos reservados.
            </p>
            <div className="flex items-center gap-4">
              <FileText className="h-3.5 w-3.5 text-slate-300" aria-hidden="true" />
              <Globe className="h-3.5 w-3.5 text-slate-300" aria-hidden="true" />
              <Webhook className="h-3.5 w-3.5 text-slate-300" aria-hidden="true" />
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
