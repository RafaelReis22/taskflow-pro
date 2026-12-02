import Link from "next/link";
import { ThemeToggle } from "@/components/theme/ThemeToggle";
import { Logo } from "@/components/brand/Logo";
import { AuthAside } from "@/components/marketing/AuthAside";

/** Telas de autenticação divididas: formulário à esquerda, painel roxo com
 * cartões do quadro à direita (no mobile, só o formulário). */
export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="grid min-h-svh bg-[var(--color-surface)] lg:grid-cols-2">
      <div className="flex flex-col px-6 py-8 sm:px-16">
        <div className="flex items-center justify-between">
          <Link href="/" aria-label="TaskFlow Pro, página inicial">
            <Logo />
          </Link>
          <ThemeToggle />
        </div>

        <main className="flex flex-1 items-center justify-center py-12">
          <div className="w-full max-w-sm">{children}</div>
        </main>

        <p className="text-xs text-[var(--color-text-muted)]">© {new Date().getFullYear()} TaskFlow Pro</p>
      </div>

      <AuthAside />
    </div>
  );
}
