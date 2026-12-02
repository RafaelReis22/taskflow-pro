import Link from "next/link";
import type { Metadata } from "next";
import { ArrowRight, BarChart3, Bell, Check, Kanban, Shield, Users, Zap } from "lucide-react";
import { ThemeToggle } from "@/components/theme/ThemeToggle";
import { Logo } from "@/components/brand/Logo";
import { BoardPreview } from "@/components/marketing/BoardPreview";
import { PLANS } from "@/lib/plans";
import { cn } from "@/lib/utils";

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

/* ─── Conteúdo ─────────────────────────────────────────────────────────── */

const NAV_LINKS = [
  { label: "Recursos", href: "#features" },
  { label: "Preços", href: "#pricing" },
  { label: "Changelog", href: "/changelog" },
  { label: "Status", href: "/status" },
];

const HOW_IT_WORKS = [
  { title: "Crie sua conta", description: "Cadastro em menos de 1 minuto. Sem cartão de crédito, sem formulário longo." },
  {
    title: "Configure sua organização",
    description: "Convide seu time, defina papéis e crie seu primeiro projeto — o onboarding guia cada passo.",
  },
  {
    title: "Comece a entregar",
    description: "Kanban, notificações e automações já ativos desde o primeiro dia, no plano gratuito.",
  },
];

const AUDIENCES = [
  { title: "Freelancers", description: "Organize projetos de clientes separadamente, com convites e visibilidade sob controle." },
  {
    title: "Agências",
    description: "Um workspace por organização, permissões por projeto e exportação de dados quando o contrato acaba.",
  },
  {
    title: "Equipes pequenas",
    description: "Kanban, comentários e notificações em tempo real sem a complexidade de ferramentas enterprise.",
  },
];

const FEATURES = [
  {
    icon: Kanban,
    title: "Kanban que mostra o atraso",
    description: "Arraste entre colunas. Prazo vencido fica vermelho no cartão e entra na barra de progresso do projeto.",
  },
  {
    icon: Shield,
    title: "Segurança enterprise",
    description: "SSO, MFA, Row Level Security no PostgreSQL, cookies HttpOnly, rate limiting e conformidade LGPD.",
  },
  {
    icon: Users,
    title: "Colaboração em tempo real",
    description: "Organizações isoladas. Convide membros, defina papéis e colabore sem conflitos.",
  },
  {
    icon: Zap,
    title: "Automações",
    description: "Webhooks configuráveis para qualquer evento. Integre com Slack, GitHub, Zapier ou seus próprios sistemas.",
  },
  {
    icon: Bell,
    title: "Notificações",
    description: "Alertas de atribuições, comentários e mudanças de situação, por e-mail e dentro do app.",
  },
  {
    icon: BarChart3,
    title: "Relatórios e exportação",
    description: "Acompanhe o progresso e exporte em CSV, PDF ou pela API REST.",
  },
];

const FOOTER_COLUMNS = [
  {
    title: "Produto",
    links: [
      { label: "Recursos", href: "#features" },
      { label: "Preços", href: "#pricing" },
      { label: "Changelog", href: "/changelog" },
      { label: "Status", href: "/status" },
    ],
  },
  {
    title: "Empresa",
    links: [
      { label: "Termos de Uso", href: "/terms" },
      { label: "Privacidade (LGPD)", href: "/privacy" },
      { label: "Reembolso", href: "/refund" },
      { label: "Suporte", href: "/support" },
    ],
  },
];

const sectionTitle = "text-3xl font-bold tracking-tight text-[var(--color-text)] md:text-4xl";

/* ─── Página ───────────────────────────────────────────────────────────── */

export default function LandingPage() {
  return (
    <div className="min-h-screen bg-[var(--color-surface)] text-[var(--color-text)]">
      <header className="sticky top-0 z-50 bg-[var(--color-band)] text-white">
        <nav className="mx-auto flex max-w-6xl items-center gap-7 px-6 py-4" aria-label="Principal">
          <Link href="/" aria-label="TaskFlow Pro, início">
            <Logo inverted />
          </Link>
          <ul className="hidden items-center gap-6 text-[15px] md:flex">
            {NAV_LINKS.map((l) => (
              <li key={l.href}>
                <Link href={l.href} className="text-white/90 hover:text-white">
                  {l.label}
                </Link>
              </li>
            ))}
          </ul>
          <div className="ml-auto flex items-center gap-3">
            <ThemeToggle className="border-white/30 text-white hover:bg-white/10 hover:text-white" />
            <Link href="/auth/login" className="px-2 text-[15px] text-white/90 hover:text-white">
              Entrar
            </Link>
            <Link
              href="/auth/register"
              className="rounded-md bg-white px-4 py-2 text-[15px] font-semibold text-[var(--color-band)] hover:bg-white/90"
            >
              Começar grátis
            </Link>
          </div>
        </nav>
      </header>

      <main>
        {/* Faixa roxa: o quadro sobe por cima da borda dela */}
        <section className="bg-[var(--color-band)] px-6 pb-56 pt-16 text-center text-white md:pt-20">
          <h1 className="mx-auto max-w-[14ch] text-5xl font-bold leading-[1.02] tracking-tight md:text-7xl">
            Projetos viram resultado.
          </h1>
          <p className="mx-auto mt-6 max-w-[44ch] text-lg leading-relaxed text-[var(--color-band-muted)] md:text-xl">
            Quadro, prazos e equipe num lugar só. Você vê o que atrasou antes da reunião, não durante.
          </p>
          <div className="mt-8 flex flex-wrap justify-center gap-3">
            <Link
              href="/auth/register"
              className="rounded-md bg-white px-5 py-3 font-semibold text-[var(--color-band)] hover:bg-white/90"
            >
              Começar grátis
            </Link>
            <Link
              href="#pricing"
              className="rounded-md border border-white/40 px-5 py-3 font-semibold text-white hover:bg-white/10"
            >
              Ver preços
            </Link>
          </div>
          <p className="mt-5 text-sm text-[var(--color-band-muted)]">
            Plano gratuito para sempre · sem cartão de crédito
          </p>
        </section>

        <div className="-mt-44 px-6">
          <BoardPreview className="mx-auto max-w-5xl" />
        </div>

        <section aria-labelledby="como-funciona" className="mx-auto max-w-5xl px-6 py-24">
          <h2 id="como-funciona" className="sr-only">
            Como funciona
          </h2>
          <ol className="grid gap-10 md:grid-cols-3">
            {HOW_IT_WORKS.map((step, i) => (
              <li key={step.title}>
                <span className="grid size-8 place-items-center rounded-full bg-[var(--color-accent-soft)] text-sm font-bold text-[var(--color-accent)]">
                  {i + 1}
                </span>
                <h3 className="mt-4 text-lg font-semibold">{step.title}</h3>
                <p className="mt-1.5 leading-relaxed text-[var(--color-text-muted)]">{step.description}</p>
              </li>
            ))}
          </ol>
        </section>

        <section className="border-y border-[var(--color-border)] bg-[var(--color-background)] px-6 py-20">
          <div className="mx-auto max-w-5xl">
            <h2 className={sectionTitle}>Feito para quem organiza projetos de verdade</h2>
            <div className="mt-10 grid md:grid-cols-3 md:divide-x md:divide-[var(--color-border)]">
              {AUDIENCES.map((a) => (
                <div key={a.title} className="py-4 md:px-8 md:first:pl-0">
                  <h3 className="text-lg font-semibold">{a.title}</h3>
                  <p className="mt-2 leading-relaxed text-[var(--color-text-muted)]">{a.description}</p>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section id="features" className="scroll-mt-20 px-6 py-24">
          <div className="mx-auto max-w-5xl">
            <h2 className={sectionTitle}>Tudo que sua equipe precisa</h2>
            <p className="mt-3 max-w-[60ch] text-lg text-[var(--color-text-muted)]">
              Do Kanban ao compliance LGPD, com segurança de nível enterprise.
            </p>
            <ul className="mt-12 grid gap-x-10 gap-y-10 md:grid-cols-3">
              {FEATURES.map(({ icon: Icon, title, description }) => (
                <li key={title}>
                  <span className="grid size-10 place-items-center rounded-lg bg-[var(--color-accent-soft)] text-[var(--color-accent)]">
                    <Icon className="size-5" aria-hidden="true" />
                  </span>
                  <h3 className="mt-4 font-semibold">{title}</h3>
                  <p className="mt-1.5 leading-relaxed text-[var(--color-text-muted)]">{description}</p>
                </li>
              ))}
            </ul>
          </div>
        </section>

        <section id="pricing" className="scroll-mt-20 bg-[var(--color-background)] px-6 py-24">
          <div className="mx-auto max-w-5xl">
            <h2 className={sectionTitle}>Preços simples</h2>
            <p className="mt-3 text-lg text-[var(--color-text-muted)]">
              Comece grátis. Faça upgrade quando precisar. Cancele quando quiser.
            </p>
            <div className="mt-12 grid gap-5 md:grid-cols-3">
              {PLANS.map((plan) => (
                <div
                  key={plan.id}
                  className={cn(
                    "flex flex-col rounded-xl border bg-[var(--color-surface)] p-6",
                    plan.highlight
                      ? "border-[var(--color-accent)] ring-1 ring-[var(--color-accent)]"
                      : "border-[var(--color-border)]"
                  )}
                >
                  <div className="flex items-center justify-between">
                    <h3 className="text-lg font-semibold">{plan.name}</h3>
                    {plan.badge && (
                      <span className="rounded-full bg-[var(--color-accent-soft)] px-2.5 py-0.5 text-xs font-bold text-[var(--color-accent)]">
                        {plan.badge}
                      </span>
                    )}
                  </div>
                  <p className="mt-3">
                    <span className="text-4xl font-bold tracking-tight">{plan.price}</span>{" "}
                    <span className="text-sm text-[var(--color-text-muted)]">{plan.period}</span>
                  </p>
                  <p className="mt-2 text-sm text-[var(--color-text-muted)]">{plan.description}</p>
                  <p className="mt-4 text-sm font-semibold">{plan.limits}</p>
                  <ul className="mt-4 flex-1 space-y-2 text-sm">
                    {plan.features.map((f) => (
                      <li key={f} className="flex gap-2">
                        <Check className="mt-0.5 size-4 shrink-0 text-[var(--color-success)]" aria-hidden="true" />
                        {f}
                      </li>
                    ))}
                  </ul>
                  <Link
                    href={plan.href}
                    className={cn(
                      "mt-6 rounded-md px-4 py-2.5 text-center font-semibold",
                      plan.highlight
                        ? "bg-[var(--color-accent)] text-white hover:bg-[var(--color-accent-hover)]"
                        : "border border-[var(--color-border)] hover:bg-[var(--color-surface-raised)]"
                    )}
                  >
                    {plan.cta}
                  </Link>
                </div>
              ))}
            </div>
          </div>
        </section>

        <section className="px-6 py-24">
          <div className="mx-auto max-w-3xl">
            <h2 className={sectionTitle}>Construído com segurança de verdade, não com promessas</h2>
            <p className="mt-5 text-lg leading-relaxed text-[var(--color-text-muted)]">
              Estamos em fase inicial de lançamento e preferimos não inventar depoimentos ou números. O que
              oferecemos hoje: isolamento de dados testado entre organizações, cookies HttpOnly, rate limiting,
              conformidade LGPD com exportação/anonimização, e um plano gratuito para você testar sem compromisso.
            </p>
            <Link
              href="/support"
              className="mt-6 inline-flex items-center gap-2 font-semibold text-[var(--color-accent)] hover:underline"
            >
              Veja perguntas frequentes sobre cobrança e segurança
              <ArrowRight className="size-4" aria-hidden="true" />
            </Link>
          </div>
        </section>

        <section className="bg-[var(--color-band)] px-6 py-20 text-white">
          <div className="mx-auto max-w-3xl text-center">
            <h2 className="text-3xl font-bold tracking-tight md:text-4xl">Comece hoje, grátis por 14 dias.</h2>
            <p className="mx-auto mt-4 max-w-lg text-[var(--color-band-muted)]">
              Sem cartão de crédito. Sem lock-in. Configure em menos de 2 minutos e convide seu time hoje mesmo.
            </p>
            <form className="mx-auto mt-8 flex max-w-md flex-col gap-3 sm:flex-row" action="/auth/register" method="GET">
              <label htmlFor="email-cta" className="sr-only">
                Seu email profissional
              </label>
              <input
                id="email-cta"
                name="email"
                type="email"
                placeholder="seu@email.com"
                className="flex-1 rounded-md border-0 bg-white px-4 py-3 text-[#172b4d] outline-none placeholder:text-[#626f86] focus-visible:ring-2 focus-visible:ring-white/60"
              />
              <button
                type="submit"
                className="rounded-md bg-[#172b4d] px-5 py-3 font-semibold text-white hover:bg-[#09326c]"
              >
                Começar grátis
              </button>
            </form>
            <p className="mt-5 text-xs text-[var(--color-band-muted)]">
              Ao continuar, você concorda com nossos{" "}
              <Link href="/terms" className="underline">
                Termos de Uso
              </Link>{" "}
              e{" "}
              <Link href="/privacy" className="underline">
                Política de Privacidade
              </Link>
              .
            </p>
          </div>
        </section>
      </main>

      <footer className="border-t border-[var(--color-border)] px-6 py-12">
        <div className="mx-auto grid max-w-6xl gap-8 md:grid-cols-4">
          <div>
            <Logo />
            <p className="mt-3 text-sm leading-relaxed text-[var(--color-text-muted)]">
              Gestão de projetos moderna para equipes que entregam resultados.
            </p>
          </div>
          {FOOTER_COLUMNS.map((col) => (
            <div key={col.title}>
              <h2 className="text-sm font-semibold">{col.title}</h2>
              <ul className="mt-3 space-y-2">
                {col.links.map((l) => (
                  <li key={l.label}>
                    <Link href={l.href} className="text-sm text-[var(--color-text-muted)] hover:text-[var(--color-text)]">
                      {l.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
          <div>
            <h2 className="text-sm font-semibold">Começar</h2>
            <Link
              href="/auth/register"
              className="mt-3 inline-block rounded-md bg-[var(--color-accent)] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[var(--color-accent-hover)]"
            >
              Criar conta grátis
            </Link>
            <p className="mt-2 text-xs text-[var(--color-text-muted)]">Sem cartão de crédito.</p>
          </div>
        </div>
        <p className="mx-auto mt-10 max-w-6xl border-t border-[var(--color-border)] pt-6 text-xs text-[var(--color-text-muted)]">
          © {new Date().getFullYear()} TaskFlow Pro. Todos os direitos reservados.
        </p>
      </footer>
    </div>
  );
}
