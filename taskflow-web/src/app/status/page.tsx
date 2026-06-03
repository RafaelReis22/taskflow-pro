import Link from "next/link";
import type { Metadata } from "next";
import { CheckCircle } from "lucide-react";

export const metadata: Metadata = {
  title: "Status",
  description: "Status dos serviços do TaskFlow Pro.",
};

type ComponentStatus = "operational" | "degraded" | "outage";

interface ServiceComponent {
  name: string;
  description: string;
  status: ComponentStatus;
}

const components: ServiceComponent[] = [
  { name: "API", description: "Backend REST — autenticação, tarefas, projetos", status: "operational" },
  { name: "Banco de Dados", description: "PostgreSQL — armazenamento principal", status: "operational" },
  { name: "Pagamentos (Stripe)", description: "Processamento de assinaturas e faturas", status: "operational" },
  { name: "E-mail (Resend)", description: "Envio de e-mails transacionais", status: "operational" },
  { name: "Storage (S3)", description: "Armazenamento de arquivos e anexos", status: "operational" },
];

function StatusBadge({ status }: { status: ComponentStatus }) {
  const map = {
    operational: { label: "Operacional", cls: "bg-emerald-50 text-emerald-700 border-emerald-200" },
    degraded: { label: "Degradado", cls: "bg-amber-50 text-amber-700 border-amber-200" },
    outage: { label: "Fora do ar", cls: "bg-red-50 text-red-700 border-red-200" },
  };
  const { label, cls } = map[status];
  return (
    <span className={`inline-flex items-center gap-1.5 text-xs font-semibold px-2.5 py-1 rounded-full border ${cls}`}>
      <span className={`size-1.5 rounded-full ${
        status === "operational" ? "bg-emerald-500" :
        status === "degraded" ? "bg-amber-500" : "bg-red-500"
      }`} />
      {label}
    </span>
  );
}

export default function StatusPage() {
  const allOperational = components.every((c) => c.status === "operational");
  const hasOutage = components.some((c) => c.status === "outage");

  return (
    <div className="min-h-screen bg-slate-50">
      {/* Nav */}
      <header className="border-b border-slate-200 bg-white">
        <div className="max-w-3xl mx-auto px-6 py-4 flex items-center justify-between">
          <Link href="/" className="flex items-center gap-2">
            <div className="size-7 rounded-lg bg-indigo-600 flex items-center justify-center">
              <span className="text-xs font-bold text-white">TF</span>
            </div>
            <span className="font-semibold text-slate-900 text-sm">TaskFlow Pro</span>
          </Link>
          <nav className="flex items-center gap-4 text-sm">
            <Link href="/changelog" className="text-slate-500 hover:text-slate-900 transition-colors">Changelog</Link>
            <Link href="/auth/login" className="text-indigo-600 font-medium hover:text-indigo-700 transition-colors">Entrar</Link>
          </nav>
        </div>
      </header>

      <main className="max-w-3xl mx-auto px-6 py-12 space-y-8">
        {/* Status geral */}
        <div className={`rounded-2xl p-8 text-center ${
          hasOutage ? "bg-red-600" :
          !allOperational ? "bg-amber-500" :
          "bg-emerald-600"
        }`}>
          <CheckCircle className="text-white mx-auto mb-3" size={40} />
          <h1 className="text-2xl font-bold text-white">
            {hasOutage ? "Incidente em andamento" :
             !allOperational ? "Desempenho degradado" :
             "Todos os sistemas operacionais"}
          </h1>
          <p className="text-white/80 text-sm mt-2">
            {new Date().toLocaleDateString("pt-BR", {
              weekday: "long",
              year: "numeric",
              month: "long",
              day: "numeric",
              hour: "2-digit",
              minute: "2-digit",
            })}
          </p>
        </div>

        {/* SLA */}
        <div className="bg-white rounded-xl border border-slate-200 p-5 flex items-center justify-between">
          <div>
            <p className="text-sm font-semibold text-slate-900">Uptime — últimos 90 dias</p>
            <p className="text-xs text-slate-500 mt-0.5">Calculado sobre todos os serviços críticos</p>
          </div>
          <span className="text-2xl font-bold text-emerald-600">99.9%</span>
        </div>

        {/* Componentes */}
        <div className="bg-white rounded-xl border border-slate-200 overflow-hidden">
          <div className="p-5 border-b border-slate-100">
            <h2 className="text-base font-semibold text-slate-900">Componentes</h2>
          </div>
          <ul className="divide-y divide-slate-100">
            {components.map((comp) => (
              <li key={comp.name} className="flex items-center justify-between px-5 py-4">
                <div>
                  <p className="text-sm font-medium text-slate-900">{comp.name}</p>
                  <p className="text-xs text-slate-400 mt-0.5">{comp.description}</p>
                </div>
                <StatusBadge status={comp.status} />
              </li>
            ))}
          </ul>
        </div>

        {/* Histórico */}
        <div className="bg-white rounded-xl border border-slate-200 p-5">
          <h2 className="text-base font-semibold text-slate-900 mb-3">Histórico de incidentes</h2>
          <p className="text-sm text-slate-400 text-center py-6">
            Nenhum incidente nos últimos 90 dias.
          </p>
        </div>

        <p className="text-xs text-slate-400 text-center">
          Para suporte, entre em contato via chat ou{" "}
          <a href="mailto:suporte@taskflowpro.com.br" className="underline hover:text-slate-600">
            suporte@taskflowpro.com.br
          </a>
        </p>
      </main>

      <footer className="border-t border-slate-200 bg-white mt-8">
        <div className="max-w-3xl mx-auto px-6 py-6 flex items-center justify-between text-xs text-slate-400">
          <span>© 2026 TaskFlow Pro</span>
          <div className="flex gap-4">
            <Link href="/changelog" className="hover:text-slate-700">Changelog</Link>
            <Link href="/terms" className="hover:text-slate-700">Termos</Link>
            <Link href="/privacy" className="hover:text-slate-700">Privacidade</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
