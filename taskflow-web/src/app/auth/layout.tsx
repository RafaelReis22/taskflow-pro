import { ThemeToggle } from "@/components/theme/ThemeToggle";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="relative min-h-svh overflow-hidden bg-white dark:bg-slate-950">
      {/* Faixa diagonal de gradiente atravessando a tela toda, estilo
          dashboard.stripe.com/login — não é um painel lateral, é um fundo
          de página inteira com uma fita colorida em diagonal por trás de
          um card branco centralizado. */}
      {/* No dark mode a fita fica bem mais discreta (opacidade reduzida) —
          na intensidade original ela brigava com o card escuro em vez de
          servir de fundo. */}
      <div
        className="pointer-events-none absolute inset-[-20%] rotate-[-18deg] blur-[60px] opacity-100 dark:opacity-30"
        aria-hidden="true"
        style={{
          background:
            "linear-gradient(90deg, transparent 8%, oklch(70% 0.18 250) 22%, oklch(72% 0.19 280) 32%, oklch(75% 0.2 30) 48%, oklch(70% 0.22 15) 58%, oklch(68% 0.24 350) 70%, transparent 88%)",
        }}
      />
      <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.1] mix-blend-overlay" aria-hidden="true" />

      <div className="absolute right-6 top-6 z-10">
        <ThemeToggle />
      </div>

      <div className="relative flex min-h-svh flex-col items-center justify-center px-6 py-12">
        <div className="mb-8 flex items-center gap-2.5">
          <div className="size-8 rounded-xl bg-[var(--color-accent)] flex items-center justify-center">
            <span className="text-sm font-bold text-white">TF</span>
          </div>
          <span className="text-lg font-semibold tracking-tight text-slate-900 dark:text-white">
            TaskFlow Pro
          </span>
        </div>

        <div className="w-full max-w-sm rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-8 shadow-2xl shadow-slate-900/10 dark:shadow-black/40">
          {children}
        </div>

        <p className="mt-8 text-xs text-white/80 [text-shadow:0_1px_3px_rgb(0_0_0_/_0.25)]">
          © {new Date().getFullYear()} TaskFlow Pro
        </p>
      </div>
    </div>
  );
}
