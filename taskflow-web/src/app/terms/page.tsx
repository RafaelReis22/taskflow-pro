import type { Metadata } from "next";
import Link from "next/link";
import { Zap } from "lucide-react";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

export const metadata: Metadata = {
  title: "Termos de Uso — TaskFlow Pro",
  description: "Leia os termos de uso do TaskFlow Pro.",
};

export default function TermsPage() {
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
          <h1 className="relative text-3xl font-bold mb-2">Termos de Uso</h1>
          <p className="relative text-slate-500 dark:text-slate-400 text-sm">Última atualização: Junho de 2026</p>
        </div>

        <div className="space-y-8 text-slate-600 dark:text-slate-300 leading-relaxed">
          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">1. Aceitação dos Termos</h2>
            <p>Ao acessar ou usar o TaskFlow Pro, você concorda com estes Termos de Uso. Se não concordar com qualquer parte destes termos, não utilize o serviço.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">2. Descrição do Serviço</h2>
            <p>O TaskFlow Pro é uma plataforma SaaS de gerenciamento de projetos que oferece recursos de organização por equipes, rastreamento de tarefas com Kanban, notificações, webhooks e controle de acesso por organização.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">3. Contas e Responsabilidades</h2>
            <p>Você é responsável por manter a confidencialidade de suas credenciais de acesso e por todas as atividades que ocorram sob sua conta. Notifique-nos imediatamente em caso de uso não autorizado.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">4. Planos e Pagamentos</h2>
            <p>O TaskFlow Pro oferece planos gratuito e pagos. Os pagamentos são processados pela Stripe. As assinaturas se renovam automaticamente ao final do período, salvo cancelamento prévio. Trials gratuitos de 14 dias estão disponíveis nos planos pagos.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">5. Dados e Privacidade</h2>
            <p>O tratamento de dados pessoais é regido pela nossa <Link href="/privacy" className="text-indigo-600 hover:text-indigo-500 underline">Política de Privacidade</Link>, em conformidade com a Lei Geral de Proteção de Dados (LGPD — Lei nº 13.709/2018).</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">6. Uso Aceitável</h2>
            <p>É proibido usar o serviço para atividades ilegais, enviar spam, tentar acessar sistemas de outros usuários ou realizar ataques de qualquer natureza contra a plataforma ou seus usuários.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">7. Disponibilidade e SLA</h2>
            <p>Nos esforçamos para manter o serviço disponível continuamente, mas não garantimos disponibilidade de 100%. O SLA formal está disponível apenas para clientes do plano Business.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">8. Cancelamento</h2>
            <p>Você pode cancelar sua assinatura a qualquer momento pelo portal de cobrança em <strong>/dashboard/billing</strong>. O acesso permanece ativo até o fim do período já pago.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">9. Limitação de Responsabilidade</h2>
            <p>O TaskFlow Pro não é responsável por danos indiretos, lucros cessantes ou perda de dados decorrentes do uso ou impossibilidade de uso do serviço.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">10. Contato</h2>
            <p>Para dúvidas sobre estes termos, entre em contato: <a href="mailto:suporte@taskflowpro.com.br" className="text-indigo-600 hover:text-indigo-500 underline">suporte@taskflowpro.com.br</a></p>
          </section>
        </div>
      </main>

      <footer className="border-t border-slate-200 dark:border-slate-800 px-6 py-6 text-center text-sm text-slate-500 dark:text-slate-400">
        <div className="flex justify-center gap-6">
          <Link href="/" className="hover:text-slate-900 dark:text-white">Início</Link>
          <Link href="/privacy" className="hover:text-slate-900 dark:text-white">Política de Privacidade</Link>
          <Link href="/refund" className="hover:text-slate-900 dark:text-white">Reembolso</Link>
          <Link href="/support" className="hover:text-slate-900 dark:text-white">Suporte</Link>
        </div>
      </footer>
    </div>
  );
}
