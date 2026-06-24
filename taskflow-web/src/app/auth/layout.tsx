import { ThemeToggle } from "@/components/theme/ThemeToggle";

export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      {/* Painel esquerdo — visual */}
      <aside className="hidden lg:flex flex-col justify-between bg-[var(--color-accent)] p-12 text-white">
        <div className="flex items-center gap-2.5">
          <div className="size-8 rounded-xl bg-white/20 flex items-center justify-center">
            <span className="text-sm font-bold">TF</span>
          </div>
          <span className="text-lg font-semibold tracking-tight">TaskFlow Pro</span>
        </div>

        <div className="space-y-4">
          <blockquote className="text-2xl font-medium leading-snug max-w-xs">
            &ldquo;Organize. Colabore. Entregue.&rdquo;
          </blockquote>
          <p className="text-white/70 text-sm leading-relaxed max-w-xs">
            Gerencie projetos e tarefas com sua equipe de forma simples e eficiente.
          </p>
        </div>

        <p className="text-white/40 text-xs">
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
