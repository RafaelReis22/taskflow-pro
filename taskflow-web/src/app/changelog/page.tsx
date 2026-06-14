import Link from "next/link";
import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "Changelog",
  description: "Novidades e atualizações do TaskFlow Pro.",
};

interface Release {
  version: string;
  date: string;
  label?: string;
  changes: string[];
}

const releases: Release[] = [
  {
    version: "v1.0.0",
    date: "Junho 2026",
    label: "Lançamento",
    changes: [
      "Lançamento oficial do TaskFlow Pro",
      "Kanban com drag-and-drop e múltiplas colunas personalizáveis",
      "Multi-tenancy com RBAC (Owner, Admin, Member)",
      "Billing via Stripe — planos Free, Pro e Business",
      "Webhooks para integração com sistemas externos",
      "Exportação de dados (JSON/CSV) com suporte a LGPD",
      "Portal do cliente Stripe para gerenciar assinatura",
      "Login social com Google (OAuth2)",
      "API Keys para integrações programáticas",
      "SSO OIDC para times enterprise",
    ],
  },
  {
    version: "v0.9.0",
    date: "Junho 2026",
    label: "Beta",
    changes: [
      "Autenticação JWT RS256 com refresh token rotation",
      "Verificação de e-mail na criação de conta",
      "Upload de anexos com armazenamento no S3",
      "Row Level Security no PostgreSQL (isolamento por organização)",
      "LGPD: exportação e anonimização de dados pessoais",
      "Notificações em tempo real via SSE",
      "Filtros, busca e ordenação de tarefas",
      "Dashboard com métricas de produtividade",
    ],
  },
  {
    version: "v0.8.0",
    date: "Maio 2026",
    label: "Alpha",
    changes: [
      "Arquitetura Clean com 10+ módulos independentes",
      "Flyway para migrations de banco de dados",
      "Rate limiting com Bucket4j",
      "Circuit breaker (Resilience4j) nos serviços de e-mail",
      "Tracing distribuído com OpenTelemetry + Jaeger",
      "Métricas com Prometheus + Grafana",
      "CI/CD com GitHub Actions (build, test, lint, SAST)",
    ],
  },
];

export default function ChangelogPage() {
  return (
    <div className="min-h-screen bg-slate-50">
      {/* Nav simples */}
      <header className="border-b border-slate-200 bg-white">
        <div className="max-w-3xl mx-auto px-6 py-4 flex items-center justify-between">
          <Link href="/" className="flex items-center gap-2">
            <div className="size-7 rounded-lg bg-indigo-600 flex items-center justify-center">
              <span className="text-xs font-bold text-white">TF</span>
            </div>
            <span className="font-semibold text-slate-900 text-sm">TaskFlow Pro</span>
          </Link>
          <nav className="flex items-center gap-4 text-sm">
            <Link href="/status" className="text-slate-500 hover:text-slate-900 transition-colors">Status</Link>
            <Link href="/auth/login" className="text-indigo-600 font-medium hover:text-indigo-700 transition-colors">Entrar</Link>
          </nav>
        </div>
      </header>

      <main className="max-w-3xl mx-auto px-6 py-12">
        <div className="relative mb-10 overflow-hidden rounded-2xl">
          <div
            className="pointer-events-none absolute -top-20 -left-10 h-56 w-56 rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(65% 0.19 265 / 0.18), transparent 70%)" }}
          />
          <h1 className="relative text-3xl font-bold text-slate-900">Changelog</h1>
          <p className="relative text-slate-500 mt-2">Acompanhe as novidades e melhorias do TaskFlow Pro.</p>
        </div>

        {/* Timeline */}
        <div className="relative">
          {/* Linha vertical */}
          <div className="absolute left-4 top-2 bottom-0 w-px bg-slate-200" aria-hidden="true" />

          <div className="space-y-12">
            {releases.map((release) => (
              <article key={release.version} className="relative pl-12">
                {/* Dot */}
                <div className="absolute left-0 top-1.5 size-8 rounded-full bg-white border-2 border-indigo-500 flex items-center justify-center">
                  <div className="size-2 rounded-full bg-indigo-500" />
                </div>

                <div className="bg-white rounded-2xl border border-slate-200 p-6 shadow-sm">
                  <div className="flex items-center gap-3 mb-4">
                    <span className="text-lg font-bold text-slate-900">{release.version}</span>
                    {release.label && (
                      <span className={`text-xs font-semibold px-2.5 py-1 rounded-full ${
                        release.label === "Lançamento"
                          ? "bg-indigo-600 text-white"
                          : release.label === "Beta"
                          ? "bg-amber-100 text-amber-700"
                          : "bg-slate-100 text-slate-600"
                      }`}>
                        {release.label}
                      </span>
                    )}
                    <span className="ml-auto text-sm text-slate-400">{release.date}</span>
                  </div>
                  <ul className="space-y-2">
                    {release.changes.map((change) => (
                      <li key={change} className="flex items-start gap-2.5 text-sm text-slate-700">
                        <span className="mt-1.5 size-1.5 rounded-full bg-indigo-400 shrink-0" aria-hidden="true" />
                        {change}
                      </li>
                    ))}
                  </ul>
                </div>
              </article>
            ))}
          </div>
        </div>
      </main>

      <footer className="border-t border-slate-200 bg-white mt-16">
        <div className="max-w-3xl mx-auto px-6 py-6 flex items-center justify-between text-xs text-slate-400">
          <span>© 2026 TaskFlow Pro</span>
          <div className="flex gap-4">
            <Link href="/status" className="hover:text-slate-700">Status</Link>
            <Link href="/terms" className="hover:text-slate-700">Termos</Link>
            <Link href="/privacy" className="hover:text-slate-700">Privacidade</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
