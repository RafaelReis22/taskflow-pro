import type { Metadata } from "next";
import Link from "next/link";
import { Zap } from "lucide-react";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

export const metadata: Metadata = {
  title: "Política de Privacidade — TaskFlow Pro",
  description: "Como o TaskFlow Pro coleta, usa e protege seus dados pessoais.",
};

export default function PrivacyPage() {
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
          <h1 className="relative text-3xl font-bold mb-2">Política de Privacidade</h1>
          <p className="relative text-slate-500 dark:text-slate-400 text-sm">Última atualização: Junho de 2026</p>
        </div>

        <div className="space-y-8 text-slate-600 dark:text-slate-300 leading-relaxed">
          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">1. Controlador de Dados</h2>
            <p>O TaskFlow Pro é o controlador dos dados pessoais coletados nesta plataforma, nos termos da Lei Geral de Proteção de Dados (LGPD — Lei nº 13.709/2018).</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">2. Dados Coletados</h2>
            <ul className="list-disc list-inside space-y-1">
              <li><strong className="text-slate-900 dark:text-white">Dados de conta:</strong> nome, e-mail, senha (em hash bcrypt)</li>
              <li><strong className="text-slate-900 dark:text-white">Dados de uso:</strong> projetos, tarefas, comentários, anexos criados</li>
              <li><strong className="text-slate-900 dark:text-white">Dados de pagamento:</strong> processados diretamente pela Stripe — não armazenamos dados de cartão</li>
              <li><strong className="text-slate-900 dark:text-white">Logs de auditoria:</strong> IPs, ações realizadas, timestamps</li>
            </ul>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">3. Finalidade do Tratamento</h2>
            <ul className="list-disc list-inside space-y-1">
              <li>Prestação do serviço de gerenciamento de projetos</li>
              <li>Comunicações transacionais (verificação de e-mail, convites, redefinição de senha)</li>
              <li>Faturamento e controle de assinaturas</li>
              <li>Segurança, prevenção de fraudes e conformidade legal</li>
            </ul>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">4. Compartilhamento de Dados</h2>
            <p>Compartilhamos dados apenas com prestadores de serviço essenciais (Stripe para pagamentos, Resend/SMTP para e-mails, AWS S3/Cloudflare R2 para armazenamento de arquivos) e somente na medida necessária.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">5. Retenção de Dados</h2>
            <p>Mantemos seus dados enquanto sua conta estiver ativa. Após o encerramento da conta, os dados são anonimizados ou excluídos em até 30 dias, salvo obrigações legais.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">6. Seus Direitos (LGPD Art. 18)</h2>
            <p className="mb-3">Você tem os seguintes direitos sobre seus dados:</p>
            <ul className="list-disc list-inside space-y-1">
              <li>Confirmação e acesso aos dados tratados</li>
              <li>Correção de dados incompletos ou inexatos</li>
              <li>Anonimização, bloqueio ou eliminação de dados desnecessários</li>
              <li>Portabilidade (exportação em formato JSON ou CSV via <strong className="text-slate-900 dark:text-white">/dashboard/export</strong>)</li>
              <li>Revogação do consentimento</li>
            </ul>
            <p className="mt-3">Para exercer esses direitos: <a href="mailto:privacidade@taskflowpro.com.br" className="text-indigo-600 hover:text-indigo-500 underline">privacidade@taskflowpro.com.br</a></p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">7. Cookies e Segurança</h2>
            <p>Utilizamos cookies <strong className="text-slate-900 dark:text-white">HttpOnly</strong> e <strong className="text-slate-900 dark:text-white">Secure</strong> para autenticação — nunca armazenamos tokens de sessão em localStorage. Os dados são transmitidos via HTTPS com HSTS habilitado.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">8. Contato e DPO</h2>
            <p>Para questões de privacidade: <a href="mailto:privacidade@taskflowpro.com.br" className="text-indigo-600 hover:text-indigo-500 underline">privacidade@taskflowpro.com.br</a></p>
          </section>
        </div>
      </main>

      <footer className="border-t border-slate-200 dark:border-slate-800 px-6 py-6 text-center text-sm text-slate-500 dark:text-slate-400">
        <div className="flex justify-center gap-6">
          <Link href="/" className="hover:text-slate-900 dark:text-white">Início</Link>
          <Link href="/terms" className="hover:text-slate-900 dark:text-white">Termos de Uso</Link>
          <Link href="/refund" className="hover:text-slate-900 dark:text-white">Reembolso</Link>
          <Link href="/support" className="hover:text-slate-900 dark:text-white">Suporte</Link>
        </div>
      </footer>
    </div>
  );
}
