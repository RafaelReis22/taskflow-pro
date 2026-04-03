import Link from "next/link";

export default function NotFound() {
  return (
    <div className="flex min-h-svh flex-col items-center justify-center gap-6 bg-[var(--color-surface)] px-4 text-center">
      <p className="text-8xl font-bold tabular-nums text-[var(--color-border)]">404</p>
      <div className="space-y-2">
        <h1 className="text-2xl font-semibold text-[var(--color-text)]">
          Página não encontrada
        </h1>
        <p className="text-[var(--color-text-muted)]">
          O endereço que você tentou acessar não existe.
        </p>
      </div>
      <Link
        href="/dashboard"
        className="inline-flex h-10 items-center justify-center rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-4 text-sm font-medium text-[var(--color-text)] hover:bg-[var(--color-surface)] transition-colors"
      >
        Voltar ao início
      </Link>
    </div>
  );
}
