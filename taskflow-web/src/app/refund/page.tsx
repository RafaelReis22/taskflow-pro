import type { Metadata } from "next";
import Link from "next/link";
import { Zap } from "lucide-react";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

export const metadata: Metadata = {
  title: "Política de Reembolso e Cancelamento — TaskFlow Pro",
  description: "Como funcionam cancelamento, reembolso e falha de pagamento no TaskFlow Pro.",
};

export default function RefundPage() {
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
          <h1 className="relative text-3xl font-bold mb-2">Política de Reembolso e Cancelamento</h1>
          <p className="relative text-slate-500 dark:text-slate-400 text-sm">Última atualização: Julho de 2026</p>
        </div>

        <div className="space-y-8 text-slate-600 dark:text-slate-300 leading-relaxed">
          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">1. Cancelamento</h2>
            <p>Você pode cancelar sua assinatura a qualquer momento pelo portal de cobrança em <strong>/dashboard/billing</strong>, sem multa ou taxa de cancelamento. O acesso aos recursos pagos permanece ativo até o fim do período já pago; ao final desse período, a organização é automaticamente rebaixada ao plano gratuito.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">2. Direito de Arrependimento (Art. 49 CDC)</h2>
            <p>Para clientes pessoa física no Brasil, garantimos reembolso integral se a solicitação for feita em até <strong className="text-slate-900 dark:text-white">7 dias corridos</strong> a partir da primeira cobrança, conforme o direito de arrependimento previsto no Código de Defesa do Consumidor. Basta enviar o pedido para o e-mail de suporte informando o e-mail da conta.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">3. Reembolso Após os 7 Dias</h2>
            <p>Após o período de arrependimento, cobranças já processadas normalmente não são reembolsadas, exceto em casos de erro de cobrança comprovado (cobrança duplicada, valor incorreto, ou falha técnica atribuível ao TaskFlow Pro). Avaliamos cada pedido individualmente — entre em contato e responderemos em até 2 dias úteis.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">4. Trial Gratuito</h2>
            <p>Os planos pagos incluem 14 dias de teste gratuito. Nenhuma cobrança é feita durante o trial. Você pode cancelar a qualquer momento antes do fim do trial sem custo algum.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">5. Falha de Pagamento</h2>
            <p>Se uma cobrança falhar, tentamos novamente automaticamente por alguns dias e notificamos por e-mail. Organizações com pagamento pendente têm acesso de escrita bloqueado até a regularização, mas os dados não são excluídos — assim que o pagamento é confirmado, o acesso é restaurado integralmente.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">6. Downgrade e Upgrade</h2>
            <p>Upgrades de plano são cobrados proporcionalmente (prorated) pela Stripe e têm efeito imediato. Downgrades entram em vigor no início do próximo ciclo de cobrança, sem reembolso do período corrente já pago.</p>
          </section>

          <section>
            <h2 className="text-xl font-semibold text-slate-900 dark:text-white mb-3">7. Como Solicitar</h2>
            <p>Envie um e-mail para <a href="mailto:suporte@taskflowpro.com.br" className="text-indigo-600 hover:text-indigo-500 underline">suporte@taskflowpro.com.br</a> com o assunto &ldquo;Reembolso&rdquo;, informando o e-mail da conta e o motivo do pedido. Veja também nossa <Link href="/support" className="text-indigo-600 hover:text-indigo-500 underline">página de suporte</Link>.</p>
          </section>
        </div>
      </main>

      <footer className="border-t border-slate-200 dark:border-slate-800 px-6 py-6 text-center text-sm text-slate-500 dark:text-slate-400">
        <div className="flex justify-center gap-6">
          <Link href="/" className="hover:text-slate-900 dark:text-white">Início</Link>
          <Link href="/terms" className="hover:text-slate-900 dark:text-white">Termos de Uso</Link>
          <Link href="/privacy" className="hover:text-slate-900 dark:text-white">Privacidade</Link>
          <Link href="/support" className="hover:text-slate-900 dark:text-white">Suporte</Link>
        </div>
      </footer>
    </div>
  );
}
