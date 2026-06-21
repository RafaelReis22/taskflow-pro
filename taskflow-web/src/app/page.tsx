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
  Star,
} from "lucide-react";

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
  },
  {
    icon: Users,
    title: "Colaboração em tempo real",
    description:
      "Multi-tenancy com organizações isoladas. Convide membros, defina papéis e colabore sem conflitos.",
  },
  {
    icon: Bell,
    title: "Notificações inteligentes",
    description:
      "Alertas de atribuições, comentários @menção e mudanças de status. Email e push em tempo real.",
  },
  {
    icon: Zap,
    title: "Automações",
    description:
      "Webhooks configuráveis para qualquer evento. Integre com Slack, GitHub, Zapier ou seus próprios sistemas.",
  },
  {
    icon: BarChart3,
    title: "Relatórios e analytics",
    description:
      "Dashboards de progresso, velocity e burndown. Exporte em CSV, PDF ou via API REST.",
  },
  {
    icon: Shield,
    title: "Segurança enterprise",
    description:
      "SSO, MFA, Row Level Security no PostgreSQL, cookies HttpOnly, rate limiting e conformidade LGPD.",
  },
];

const TESTIMONIALS = [
  {
    quote:
      "Migramos de três ferramentas para o TaskFlow Pro em uma semana. A produtividade do time aumentou 40% só pela centralização.",
    name: "Rodrigo Mendes",
    role: "CTO · Fintech Nordeste",
    initials: "RM",
    color: "from-violet-500 to-indigo-500",
  },
  {
    quote:
      "O controle de acesso por organização é exatamente o que precisávamos para separar projetos de clientes diferentes sem complexidade.",
    name: "Camila Torres",
    role: "Product Manager · Agência Digital SP",
    initials: "CT",
    color: "from-indigo-500 to-cyan-500",
  },
  {
    quote:
      "A conformidade LGPD com exportação e anonimização de dados foi determinante para aprovar a ferramenta com nosso jurídico.",
    name: "Felipe Alves",
    role: "Engineering Lead · HealthTech RJ",
    initials: "FA",
    color: "from-cyan-500 to-teal-500",
  },
];

const COMPANIES = ["Fintech Norte", "AgênciaHub", "HealthIO", "EdTech BR", "Logistics+", "RetailOS"];

/* ─── Kanban mockup ────────────────────────────────────────────────────── */

function KanbanMockup() {
  const columns = [
    {
      label: "A Fazer",
      color: "text-slate-400",
      cards: [
        { title: "Redesign onboarding", tag: "Design", tagColor: "bg-violet-500/20 text-violet-300" },
        { title: "API de pagamentos", tag: "Backend", tagColor: "bg-indigo-500/20 text-indigo-300" },
      ],
    },
    {
      label: "Em Andamento",
      color: "text-blue-400",
      cards: [
        { title: "Integração Stripe", tag: "Backend", tagColor: "bg-indigo-500/20 text-indigo-300" },
        { title: "Dashboard métricas", tag: "Frontend", tagColor: "bg-cyan-500/20 text-cyan-300" },
        { title: "Testes de carga", tag: "QA", tagColor: "bg-yellow-500/20 text-yellow-300" },
      ],
    },
    {
      label: "Em Revisão",
      color: "text-yellow-400",
      cards: [
        { title: "Autenticação MFA", tag: "Security", tagColor: "bg-red-500/20 text-red-300" },
      ],
    },
    {
      label: "Concluído",
      color: "text-green-400",
      cards: [
        { title: "Deploy infra AWS", tag: "DevOps", tagColor: "bg-green-500/20 text-green-300" },
        { title: "Documentação API", tag: "Docs", tagColor: "bg-slate-500/20 text-slate-300" },
      ],
    },
  ];

  return (
    <div
      className="relative mx-auto mt-16 max-w-5xl overflow-hidden rounded-2xl border border-slate-700/50 shadow-2xl"
      style={{ background: "#0F0F1A" }}
    >
      {/* Window chrome */}
      <div className="flex items-center gap-2 border-b border-slate-800 px-5 py-3" style={{ background: "#0A0A0F" }}>
        <div className="h-3 w-3 rounded-full bg-red-500/70" />
        <div className="h-3 w-3 rounded-full bg-yellow-500/70" />
        <div className="h-3 w-3 rounded-full bg-green-500/70" />
        <div className="mx-auto h-5 w-48 rounded bg-slate-800" />
      </div>
      {/* App toolbar */}
      <div className="flex items-center justify-between border-b border-slate-800/50 px-5 py-2.5">
        <div className="flex items-center gap-3">
          <div className="h-4 w-4 rounded bg-indigo-500/30" />
          <div className="h-3 w-28 rounded bg-slate-700" />
        </div>
        <div className="flex gap-2">
          <div className="h-6 w-16 rounded-md bg-slate-800" />
          <div className="h-6 w-20 rounded-md bg-indigo-500/40" />
        </div>
      </div>
      {/* Columns */}
      <div className="grid grid-cols-4 gap-3 p-4">
        {columns.map((col) => (
          <div key={col.label} className="flex flex-col gap-2">
            <div className="flex items-center justify-between px-1">
              <span className={`text-xs font-semibold ${col.color}`}>{col.label}</span>
              <span className="text-xs text-slate-600">{col.cards.length}</span>
            </div>
            <div className="flex flex-col gap-2">
              {col.cards.map((card) => (
                <div
                  key={card.title}
                  className="rounded-xl border border-slate-700/50 bg-slate-800/60 p-3 transition-transform hover:-translate-y-0.5"
                >
                  <p className="mb-2 text-xs font-medium text-slate-200 leading-tight">{card.title}</p>
                  <span className={`rounded-full px-2 py-0.5 text-[10px] font-medium ${card.tagColor}`}>
                    {card.tag}
                  </span>
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
      {/* Gradient overlay at bottom */}
      <div
        className="pointer-events-none absolute bottom-0 left-0 right-0 h-20"
        style={{ background: "linear-gradient(to top, #0A0A0F, transparent)" }}
      />
    </div>
  );
}

/* ─── Page ──────────────────────────────────────────────────────────────── */

export default function LandingPage() {
  return (
    <div className="min-h-screen text-slate-100" style={{ background: "#0A0A0F" }}>

      {/* ── Nav ── */}
      <header
        className="sticky top-0 z-50 border-b border-slate-800/60 backdrop-blur-xl"
        style={{ background: "rgba(10,10,15,0.85)" }}
      >
        <div className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500 shadow-lg shadow-indigo-500/30">
              <Zap className="h-4 w-4 text-white" />
            </div>
            <span className="text-lg font-bold tracking-tight">TaskFlow Pro</span>
          </div>

          <nav className="hidden items-center gap-8 text-sm text-slate-400 md:flex">
            <Link href="#features" className="transition-colors hover:text-slate-100">Recursos</Link>
            <Link href="#pricing" className="transition-colors hover:text-slate-100">Preços</Link>
            <Link href="/changelog" className="transition-colors hover:text-slate-100">Changelog</Link>
            <Link href="/status" className="transition-colors hover:text-slate-100">Status</Link>
          </nav>

          <div className="flex items-center gap-3">
            <Link
              href="/auth/login"
              className="hidden text-sm text-slate-400 transition-colors hover:text-slate-100 sm:block"
            >
              Entrar
            </Link>
            <Link
              href="/auth/register"
              className="rounded-lg bg-indigo-500 px-4 py-2 text-sm font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400 hover:shadow-indigo-400/30"
            >
              Começar grátis
            </Link>
          </div>
        </div>
      </header>

      <main>

        {/* ── Hero ── */}
        <section className="relative overflow-hidden px-6 pb-0 pt-24 text-center md:pt-36">
          {/* Background glow */}
          <div
            className="pointer-events-none absolute inset-0"
            aria-hidden="true"
            style={{
              background: "radial-gradient(ellipse 70% 45% at 50% -5%, oklch(56% 0.22 265 / 0.22), transparent)",
            }}
          />
          {/* Grid texture */}
          <div
            className="pointer-events-none absolute inset-0 opacity-[0.03]"
            aria-hidden="true"
            style={{
              backgroundImage:
                "linear-gradient(#ffffff 1px, transparent 1px), linear-gradient(90deg, #ffffff 1px, transparent 1px)",
              backgroundSize: "60px 60px",
            }}
          />

          <div className="relative mx-auto max-w-4xl">
            <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-indigo-500/30 bg-indigo-500/10 px-4 py-1.5 text-sm font-medium text-indigo-300">
              <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-indigo-400" />
              Novo · SSO, MFA e NFS-e automática já disponíveis
            </div>

            <h1
              className="mb-6 font-extrabold leading-[1.08] tracking-tight"
              style={{ fontSize: "clamp(2.5rem, 5vw + 1rem, 5rem)" }}
            >
              Onde projetos
              <br />
              <span
                style={{
                  background: "linear-gradient(135deg, oklch(70% 0.18 265), oklch(62% 0.22 295))",
                  WebkitBackgroundClip: "text",
                  WebkitTextFillColor: "transparent",
                  backgroundClip: "text",
                }}
              >
                viram resultados.
              </span>
            </h1>

            <p
              className="mx-auto mb-10 max-w-2xl leading-relaxed text-slate-400"
              style={{ fontSize: "clamp(1rem, 1.5vw + 0.5rem, 1.25rem)" }}
            >
              TaskFlow Pro é a plataforma de gestão de projetos para equipes que
              levam entrega a sério. Kanban inteligente, colaboração em tempo real,
              automações e segurança enterprise — tudo em um só lugar.
            </p>

            <div className="flex flex-col items-center gap-4 sm:flex-row sm:justify-center">
              <Link
                href="/auth/register"
                className="group inline-flex items-center gap-2.5 rounded-xl bg-indigo-500 px-8 py-4 text-base font-semibold text-white shadow-xl shadow-indigo-500/25 transition hover:bg-indigo-400 hover:shadow-indigo-400/30"
              >
                Começar grátis
                <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-0.5" />
              </Link>
              <Link
                href="/auth/login"
                className="inline-flex items-center gap-2 rounded-xl border border-slate-700 px-8 py-4 text-base font-semibold text-slate-300 transition hover:border-slate-500 hover:text-slate-100"
              >
                Ver demonstração
              </Link>
            </div>

            <p className="mt-5 text-sm text-slate-600">
              Plano gratuito para sempre · Sem cartão de crédito · Setup em 2 minutos
            </p>
          </div>

          <KanbanMockup />
        </section>

        {/* ── Social proof ── */}
        <section className="border-y border-slate-800/50 px-6 py-10" style={{ background: "#0F0F1A" }}>
          <div className="mx-auto max-w-5xl">
            <p className="mb-8 text-center text-sm font-medium text-slate-500">
              Utilizado por mais de <span className="text-slate-300">500 equipes</span> em todo o Brasil
            </p>
            <div className="flex flex-wrap items-center justify-center gap-8">
              {COMPANIES.map((name) => (
                <div key={name} className="flex items-center gap-2 opacity-40 grayscale transition hover:opacity-70 hover:grayscale-0">
                  <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500/30 text-xs font-bold text-indigo-300">
                    {name.slice(0, 2).toUpperCase()}
                  </div>
                  <span className="text-sm font-medium text-slate-400">{name}</span>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* ── Features ── */}
        <section id="features" className="px-6 py-28">
          <div className="mx-auto max-w-6xl">
            <div className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-400">Funcionalidades</p>
              <h2
                className="mb-4 font-bold"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Tudo que sua equipe precisa
              </h2>
              <p className="mx-auto max-w-xl text-slate-400">
                Do Kanban ao compliance LGPD, TaskFlow Pro cobre o ciclo completo
                de gestão de projetos com segurança de nível enterprise.
              </p>
            </div>

            <div className="grid gap-5 md:grid-cols-2 lg:grid-cols-3">
              {FEATURES.map(({ icon: Icon, title, description }, i) => (
                <article
                  key={title}
                  className="group relative overflow-hidden rounded-2xl border border-slate-800 p-7 transition hover:border-indigo-500/40"
                  style={{ background: "#0F0F1A" }}
                >
                  {/* Subtle corner glow on hover */}
                  <div
                    className="pointer-events-none absolute -right-8 -top-8 h-32 w-32 rounded-full opacity-0 transition-opacity duration-500 group-hover:opacity-100"
                    style={{ background: "radial-gradient(circle, oklch(56% 0.22 265 / 0.12), transparent)" }}
                    aria-hidden="true"
                  />
                  <div
                    className="mb-5 flex h-11 w-11 items-center justify-center rounded-xl border border-indigo-500/20 bg-indigo-500/10 text-indigo-400 transition group-hover:border-indigo-500/40 group-hover:bg-indigo-500/15"
                    aria-hidden="true"
                  >
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mb-2 font-semibold text-slate-100">{title}</h3>
                  <p className="text-sm leading-relaxed text-slate-400">{description}</p>
                  {i === 0 && (
                    <div className="mt-4 inline-flex items-center gap-1.5 text-xs font-medium text-indigo-400">
                      <Globe className="h-3 w-3" /> Disponível em todos os planos
                    </div>
                  )}
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* ── Pricing ── */}
        <section id="pricing" className="px-6 py-28" style={{ background: "#0F0F1A" }}>
          <div className="mx-auto max-w-6xl">
            <div className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-400">Preços</p>
              <h2
                className="mb-4 font-bold"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Simples e transparente
              </h2>
              <p className="text-slate-400">
                Comece grátis. Faça upgrade quando precisar. Cancele quando quiser.
              </p>
            </div>

            <div className="grid gap-6 md:grid-cols-3">
              {PLANS.map((plan) => (
                <article
                  key={plan.name}
                  className={`relative flex flex-col rounded-2xl border p-8 transition ${
                    plan.highlight
                      ? "border-indigo-500/60 shadow-2xl shadow-indigo-500/10"
                      : "border-slate-800 hover:border-slate-700"
                  }`}
                  style={{
                    background: plan.highlight
                      ? "linear-gradient(135deg, rgba(99,102,241,0.08), rgba(139,92,246,0.04))"
                      : "#0A0A0F",
                  }}
                >
                  {plan.highlight && (
                    <div className="absolute -top-4 left-1/2 -translate-x-1/2">
                      <span className="rounded-full bg-indigo-500 px-4 py-1.5 text-xs font-bold text-white shadow-lg shadow-indigo-500/40">
                        Mais popular
                      </span>
                    </div>
                  )}

                  <div className="mb-7">
                    <h3 className="mb-1 text-lg font-bold text-slate-100">{plan.name}</h3>
                    <p className="mb-5 text-sm text-slate-500">{plan.description}</p>
                    <div className="flex items-baseline gap-1.5">
                      <span className="text-4xl font-extrabold tabular-nums text-slate-50">
                        {plan.price}
                      </span>
                      <span className="text-sm text-slate-500">{plan.period}</span>
                    </div>
                    <p className="mt-2 text-xs text-slate-600">{plan.limits}</p>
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
                    className={`mt-auto rounded-xl px-6 py-3.5 text-center text-sm font-semibold transition ${
                      plan.highlight
                        ? "bg-indigo-500 text-white shadow-lg shadow-indigo-500/25 hover:bg-indigo-400"
                        : "border border-slate-700 text-slate-300 hover:border-slate-500 hover:text-slate-100"
                    }`}
                  >
                    {plan.cta}
                  </Link>
                </article>
              ))}
            </div>

            <p className="mt-8 text-center text-sm text-slate-600">
              Precisa de um plano customizado?{" "}
              <Link href="/auth/register" className="text-indigo-400 transition hover:text-indigo-300">
                Fale com nossa equipe
              </Link>
            </p>
          </div>
        </section>

        {/* ── Testimonials ── */}
        <section className="px-6 py-28">
          <div className="mx-auto max-w-6xl">
            <div className="mb-16 text-center">
              <p className="mb-3 text-sm font-semibold uppercase tracking-widest text-indigo-400">Depoimentos</p>
              <h2
                className="mb-4 font-bold"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.75rem)" }}
              >
                Quem usa, recomenda
              </h2>
            </div>

            <div className="grid gap-6 md:grid-cols-3">
              {TESTIMONIALS.map(({ quote, name, role, initials, color }) => (
                <article
                  key={name}
                  className="flex flex-col gap-5 rounded-2xl border border-slate-800 p-7 transition hover:border-slate-700"
                  style={{ background: "#0F0F1A" }}
                >
                  <div className="flex gap-1">
                    {Array.from({ length: 5 }).map((_, i) => (
                      <Star key={i} className="h-4 w-4 fill-indigo-400 text-indigo-400" />
                    ))}
                  </div>
                  <blockquote className="flex-1 text-sm leading-relaxed text-slate-300">
                    &ldquo;{quote}&rdquo;
                  </blockquote>
                  <footer className="flex items-center gap-3">
                    <div
                      className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-gradient-to-br ${color} text-xs font-bold text-white`}
                    >
                      {initials}
                    </div>
                    <div>
                      <p className="text-sm font-semibold text-slate-100">{name}</p>
                      <p className="text-xs text-slate-500">{role}</p>
                    </div>
                  </footer>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* ── Final CTA ── */}
        <section className="px-6 pb-28">
          <div
            className="relative mx-auto max-w-4xl overflow-hidden rounded-3xl border border-indigo-500/20 p-14 text-center"
            style={{
              background: "linear-gradient(135deg, rgba(99,102,241,0.12), rgba(139,92,246,0.06), rgba(10,10,15,0))",
            }}
          >
            <div
              className="pointer-events-none absolute inset-0 rounded-3xl"
              aria-hidden="true"
              style={{
                background: "radial-gradient(ellipse 60% 60% at 50% 110%, oklch(56% 0.22 265 / 0.18), transparent)",
              }}
            />
            <div className="relative">
              <h2
                className="mb-4 font-bold"
                style={{ fontSize: "clamp(1.75rem, 3vw + 0.5rem, 2.5rem)" }}
              >
                Comece hoje, grátis por 14 dias.
              </h2>
              <p className="mx-auto mb-10 max-w-lg text-slate-400">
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
                  className="flex-1 rounded-xl border border-slate-700 bg-slate-900 px-4 py-3.5 text-sm text-slate-100 outline-none placeholder:text-slate-500 focus:border-indigo-500 focus:ring-2 focus:ring-indigo-500/20 transition"
                />
                <button
                  type="submit"
                  className="inline-flex items-center justify-center gap-2 rounded-xl bg-indigo-500 px-6 py-3.5 text-sm font-semibold text-white shadow-lg shadow-indigo-500/25 transition hover:bg-indigo-400"
                >
                  Começar grátis
                  <ArrowRight className="h-4 w-4" />
                </button>
              </form>

              <p className="mt-5 text-xs text-slate-600">
                Ao continuar, você concorda com nossos{" "}
                <Link href="/terms" className="text-slate-500 underline hover:text-slate-400 transition">
                  Termos de Uso
                </Link>{" "}
                e{" "}
                <Link href="/privacy" className="text-slate-500 underline hover:text-slate-400 transition">
                  Política de Privacidade
                </Link>
                .
              </p>
            </div>
          </div>
        </section>

      </main>

      {/* ── Footer ── */}
      <footer className="border-t border-slate-800/50 px-6 py-12" style={{ background: "#0A0A0F" }}>
        <div className="mx-auto max-w-6xl">
          <div className="mb-10 grid gap-8 md:grid-cols-4">
            {/* Brand */}
            <div className="md:col-span-1">
              <div className="mb-4 flex items-center gap-2.5">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-500 shadow-lg shadow-indigo-500/30">
                  <Zap className="h-4 w-4 text-white" />
                </div>
                <span className="text-base font-bold text-slate-100">TaskFlow Pro</span>
              </div>
              <p className="text-sm leading-relaxed text-slate-500">
                Gestão de projetos moderna para equipes que entregam resultados.
              </p>
            </div>

            {/* Produto */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-500">Produto</p>
              <ul className="flex flex-col gap-2.5">
                {[
                  { label: "Funcionalidades", href: "#features" },
                  { label: "Preços", href: "#pricing" },
                  { label: "Changelog", href: "/changelog" },
                  { label: "Status", href: "/status" },
                ].map(({ label, href }) => (
                  <li key={label}>
                    <Link href={href} className="text-sm text-slate-500 transition hover:text-slate-300">
                      {label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* Empresa */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-500">Empresa</p>
              <ul className="flex flex-col gap-2.5">
                {[
                  { label: "Termos de Uso", href: "/terms" },
                  { label: "Privacidade (LGPD)", href: "/privacy" },
                  { label: "Reembolso", href: "/refund" },
                  { label: "Suporte", href: "/support" },
                ].map(({ label, href }) => (
                  <li key={label}>
                    <Link href={href} className="text-sm text-slate-500 transition hover:text-slate-300">
                      {label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            {/* CTA */}
            <div>
              <p className="mb-4 text-xs font-semibold uppercase tracking-wider text-slate-500">Começar</p>
              <Link
                href="/auth/register"
                className="inline-flex items-center gap-2 rounded-lg bg-indigo-500 px-4 py-2.5 text-sm font-semibold text-white shadow-md shadow-indigo-500/20 transition hover:bg-indigo-400"
              >
                Criar conta grátis
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
              <p className="mt-3 text-xs text-slate-600">Sem cartão de crédito.</p>
            </div>
          </div>

          <div className="flex flex-col items-center justify-between gap-4 border-t border-slate-800/50 pt-8 md:flex-row">
            <p className="text-xs text-slate-600">
              © {new Date().getFullYear()} TaskFlow Pro. Todos os direitos reservados.
            </p>
            <div className="flex items-center gap-4">
              <FileText className="h-3.5 w-3.5 text-slate-700" aria-hidden="true" />
              <Globe className="h-3.5 w-3.5 text-slate-700" aria-hidden="true" />
              <Webhook className="h-3.5 w-3.5 text-slate-700" aria-hidden="true" />
            </div>
          </div>
        </div>
      </footer>
    </div>
  );
}
