import type { Metadata } from "next";
import Link from "next/link";
import { Zap, Mail, Clock, MessageCircle } from "lucide-react";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

export const metadata: Metadata = {
  title: "Suporte — TaskFlow Pro",
  description: "Fale com o suporte do TaskFlow Pro e tire dúvidas sobre cobrança, segurança e cancelamento.",
};

const FAQ = [
  {
    question: "Como funciona a cobrança?",
    answer:
      "As assinaturas são processadas pela Stripe e renovam automaticamente ao fim de cada ciclo (mensal ou anual, conforme o plano escolhido). Você pode ver faturas e atualizar o cartão a qualquer momento em /dashboard/billing.",
  },
  {
    question: "Posso cancelar quando quiser?",
    answer:
      "Sim, sem multa. O cancelamento é feito pelo portal de cobrança e o acesso pago permanece ativo até o fim do período já pago. Veja detalhes na Política de Reembolso e Cancelamento.",
  },
  {
    question: "Tenho direito a reembolso?",
    answer:
      "Sim, reembolso integral em até 7 dias corridos da primeira cobrança (direito de arrependimento do CDC). Após esse prazo, avaliamos caso a caso — veja a página de Reembolso para detalhes.",
  },
  {
    question: "Meus dados ficam isolados de outras empresas na plataforma?",
    answer:
      "Sim. Cada organização tem isolamento de dados reforçado por Row Level Security no PostgreSQL, e todo acesso passa por checagem de pertencimento à organização — coberto por testes automatizados de isolamento multi-tenant.",
  },
  {
    question: "Como reporto um problema de segurança?",
    answer:
      "Envie um e-mail para seguranca@taskflowpro.com.br com os detalhes. Tratamos relatos de segurança com prioridade e não usamos ações legais contra pesquisadores que reportam de boa-fé.",
  },
  {
    question: "Onde meus dados ficam armazenados?",
    answer:
      "O banco de dados e os anexos são armazenados em infraestrutura própria, com backups. Consulte a Política de Privacidade para detalhes sobre retenção e exportação de dados (LGPD).",
  },
];

export default function SupportPage() {
  return (
    <div className="min-h-screen bg-white dark:bg-slate-950 text-slate-900 dark:text-white">
      <header className="border-b border-slate-200 dark:border-slate-800 px-6 py-4">
        <div className="mx-auto flex max-w-3xl items-center justify-between gap-2">
          <Link href="/" className="flex items-center gap-2">
            <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-indigo-500">
              <Zap className="h-3.5 w-3.5 text-white" />
            </div>
            <span className="font-bold text-slate-900 dark:text-white">TaskFlow Pro</span>
          </Link>
          <ThemeToggle />
        </div>
      </header>

      <main className="mx-auto max-w-3xl px-6 py-16">
        <div className="relative mb-10 overflow-hidden rounded-2xl">
          <div
            className="pointer-events-none absolute -top-20 -left-10 h-56 w-56 rounded-full blur-3xl"
            aria-hidden="true"
            style={{ background: "radial-gradient(circle, oklch(65% 0.19 265 / 0.2), transparent 70%)" }}
          />
          <h1 className="relative text-3xl font-bold mb-2">Suporte</h1>
          <p className="relative text-slate-500 dark:text-slate-400 text-sm">
            Estamos aqui para ajudar. Veja abaixo como falar com a gente e as dúvidas mais comuns.
          </p>
        </div>

        <div className="mb-12 grid gap-4 sm:grid-cols-3">
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 p-5">
            <Mail className="mb-3 h-5 w-5 text-indigo-500" />
            <p className="text-sm font-semibold text-slate-900 dark:text-white mb-1">E-mail</p>
            <a href="mailto:suporte@taskflowpro.com.br" className="text-sm text-indigo-600 hover:text-indigo-500 underline">
              suporte@taskflowpro.com.br
            </a>
          </div>
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 p-5">
            <Clock className="mb-3 h-5 w-5 text-indigo-500" />
            <p className="text-sm font-semibold text-slate-900 dark:text-white mb-1">Tempo de resposta</p>
            <p className="text-sm text-slate-500 dark:text-slate-400">Até 2 dias úteis (planos pagos têm prioridade)</p>
          </div>
          <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-900 p-5">
            <MessageCircle className="mb-3 h-5 w-5 text-indigo-500" />
            <p className="text-sm font-semibold text-slate-900 dark:text-white mb-1">Chat</p>
            <p className="text-sm text-slate-500 dark:text-slate-400">Disponível dentro do app para usuários autenticados</p>
          </div>
        </div>

        <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-4">Perguntas frequentes</h2>
        <div className="space-y-6">
          {FAQ.map(({ question, answer }) => (
            <div key={question} className="border-b border-slate-200 dark:border-slate-800 pb-5">
              <p className="font-medium text-slate-900 dark:text-white mb-2">{question}</p>
              <p className="text-sm text-slate-600 dark:text-slate-400 leading-relaxed">{answer}</p>
            </div>
          ))}
        </div>

        <p className="mt-10 text-sm text-slate-500 dark:text-slate-400">
          Veja também os{" "}
          <Link href="/terms" className="text-indigo-600 hover:text-indigo-500 underline">Termos de Uso</Link>,{" "}
          a <Link href="/privacy" className="text-indigo-600 hover:text-indigo-500 underline">Política de Privacidade</Link> e a{" "}
          <Link href="/refund" className="text-indigo-600 hover:text-indigo-500 underline">Política de Reembolso</Link>.
        </p>
      </main>

      <footer className="border-t border-slate-200 dark:border-slate-800 px-6 py-6 text-center text-sm text-slate-500 dark:text-slate-400">
        <div className="flex justify-center gap-6">
          <Link href="/" className="hover:text-slate-900 dark:text-white">Início</Link>
          <Link href="/terms" className="hover:text-slate-900 dark:text-white">Termos de Uso</Link>
          <Link href="/privacy" className="hover:text-slate-900 dark:text-white">Privacidade</Link>
        </div>
      </footer>
    </div>
  );
}
