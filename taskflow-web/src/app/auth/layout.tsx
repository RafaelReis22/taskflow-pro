import { ThemeToggle } from "@/components/theme/ThemeToggle";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      {/* Painel esquerdo — mesma malha de gradiente + grão do hero da
          landing, em vez de um bloco de cor sólida (o antigo era exatamente
          o padrão "hero genérico" banido nas regras de design). */}
      <aside className="relative hidden lg:flex flex-col justify-between overflow-hidden bg-slate-950 p-12 text-white">
        <div
          className="animate-aurora pointer-events-none absolute -top-32 -left-20 h-[32rem] w-[32rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(60% 0.2 265 / 0.6), transparent 70%)" }}
        />
        <div
          className="animate-aurora-delay pointer-events-none absolute bottom-[-8rem] right-[-6rem] h-[28rem] w-[28rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(62% 0.2 320 / 0.5), transparent 70%)" }}
        />
        <div
          className="animate-aurora-slow pointer-events-none absolute top-1/3 right-1/4 h-[20rem] w-[20rem] rounded-full blur-3xl"
          aria-hidden="true"
          style={{ background: "radial-gradient(circle, oklch(70% 0.16 190 / 0.35), transparent 70%)" }}
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.12] mix-blend-overlay" aria-hidden="true" />

        <div className="relative flex items-center gap-2.5">
          <div className="size-8 rounded-xl bg-white/20 flex items-center justify-center">
            <span className="text-sm font-bold">TF</span>
          </div>
          <span className="text-lg font-semibold tracking-tight">TaskFlow Pro</span>
        </div>

        <div className="relative space-y-4">
          <blockquote className="text-3xl font-bold leading-[1.1] tracking-tight max-w-xs">
            &ldquo;Organize. Colabore. Entregue.&rdquo;
          </blockquote>
          <p className="text-white/70 text-sm leading-relaxed max-w-xs">
            Gerencie projetos e tarefas com sua equipe de forma simples e eficiente.
          </p>
        </div>

        <p className="relative text-white/40 text-xs">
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
