import { ThemeToggle } from "@/components/theme/ThemeToggle";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      {/* Painel esquerdo — gradiente claro e suave, mesma linguagem do hero
          da landing page (multi-tom pastel sobre fundo branco) em vez do
          escuro que não combinava com o resto do produto, que é claro. */}
      <aside className="relative hidden lg:flex flex-col justify-between overflow-hidden bg-white p-12 text-slate-900">
        <div
          className="animate-aurora pointer-events-none absolute -top-24 -left-24 h-[38rem] w-[38rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(68% 0.21 265 / 0.65), transparent 70%)" }}
        />
        <div
          className="animate-aurora-delay pointer-events-none absolute top-1/4 -right-16 h-[32rem] w-[32rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(72% 0.2 320 / 0.55), transparent 70%)" }}
        />
        <div
          className="animate-aurora-slow pointer-events-none absolute bottom-[-10rem] left-1/4 h-[30rem] w-[30rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(76% 0.18 190 / 0.5), transparent 70%)" }}
        />
        <div
          className="animate-aurora-delay pointer-events-none absolute bottom-1/4 right-1/4 h-[22rem] w-[22rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(80% 0.19 55 / 0.35), transparent 70%)", animationDuration: "24s" }}
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.15] mix-blend-overlay" aria-hidden="true" />
        <div
          className="pointer-events-none absolute inset-0 opacity-[0.035]"
          aria-hidden="true"
          style={{
            backgroundImage:
              "linear-gradient(#0f172a 1px, transparent 1px), linear-gradient(90deg, #0f172a 1px, transparent 1px)",
            backgroundSize: "60px 60px",
          }}
        />

        <div className="relative flex items-center gap-2.5">
          <div className="size-8 rounded-xl bg-[var(--color-accent)] flex items-center justify-center shadow-lg shadow-indigo-500/25">
            <span className="text-sm font-bold text-white">TF</span>
          </div>
          <span className="text-lg font-semibold tracking-tight">TaskFlow Pro</span>
        </div>

        <div className="relative space-y-4">
          <blockquote className="text-3xl font-bold leading-[1.1] tracking-tight max-w-xs">
            &ldquo;Organize. Colabore. Entregue.&rdquo;
          </blockquote>
          <p className="text-slate-500 text-sm leading-relaxed max-w-xs">
            Gerencie projetos e tarefas com sua equipe de forma simples e eficiente.
          </p>
        </div>

        <p className="relative text-slate-400 text-xs">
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
