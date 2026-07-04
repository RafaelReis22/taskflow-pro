import { ThemeToggle } from "@/components/theme/ThemeToggle";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      {/* Painel esquerdo — exatamente a mesma malha de gradiente do hero da
          landing (src/app/page.tsx), copiada com os mesmos valores, não uma
          variação nova — pra ficar realmente igual, como pedido. */}
      <aside className="relative hidden lg:flex flex-col justify-between overflow-hidden bg-white dark:bg-slate-950 p-12 text-slate-900 dark:text-white">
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

        <div className="relative flex items-center gap-2.5">
          <div className="size-8 rounded-xl bg-[var(--color-accent)] flex items-center justify-center">
            <span className="text-sm font-bold text-white">TF</span>
          </div>
          <span className="text-lg font-semibold tracking-tight">TaskFlow Pro</span>
        </div>

        <div className="relative space-y-4">
          <blockquote className="text-2xl font-medium leading-snug max-w-xs">
            &ldquo;Organize. Colabore. Entregue.&rdquo;
          </blockquote>
          <p className="text-slate-500 dark:text-white/70 text-sm leading-relaxed max-w-xs">
            Gerencie projetos e tarefas com sua equipe de forma simples e eficiente.
          </p>
        </div>

        <p className="relative text-slate-400 dark:text-white/40 text-xs">
          © {new Date().getFullYear()} TaskFlow Pro
        </p>
      </aside>

      {/* Painel direito — formulário */}
      <main className="relative flex items-center justify-center px-6 py-12 bg-[var(--color-surface)]">
        <div className="absolute right-6 top-6">
          <ThemeToggle />
        </div>
        <div className="w-full max-w-sm">{children}</div>
      </main>
    </div>
  );
}
