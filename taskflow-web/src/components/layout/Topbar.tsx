"use client";

import { Bell, Search } from "lucide-react";
import Link from "next/link";
import { cn } from "@/lib/utils";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

interface TopbarProps {
  title?: string;
  /** Linha pequena acima do título, ex.: "Projetos / Nome do projeto". */
  breadcrumb?: React.ReactNode;
  children?: React.ReactNode;
}

function triggerSearch() {
  window.dispatchEvent(
    new KeyboardEvent("keydown", { key: "k", metaKey: true, bubbles: true }),
  );
}

export function Topbar({ title, breadcrumb, children }: TopbarProps) {
  return (
    <header className="flex min-h-16 shrink-0 items-center gap-4 border-b border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-2.5">
      {(title || breadcrumb) && (
        <div className="min-w-0">
          {breadcrumb && (
            <div className="truncate text-[13px] text-[var(--color-text-muted)]">
              {breadcrumb}
            </div>
          )}
          {title && (
            <h1 className="truncate text-xl font-semibold leading-tight text-[var(--color-text)]">
              {title}
            </h1>
          )}
        </div>
      )}
      {children}
      <div className="ml-auto flex items-center gap-2">
        <button
          onClick={triggerSearch}
          className={cn(
            "flex items-center gap-2 h-9 min-w-[200px] px-3 rounded-md text-sm",
            "text-[var(--color-text-muted)] bg-[var(--color-surface)] border border-[var(--color-border)]",
            "hover:border-[var(--color-text-muted)] transition-colors",
          )}
          aria-label="Buscar"
        >
          <Search className="size-3.5" aria-hidden="true" />
          <span className="hidden sm:inline flex-1 text-left text-[13px]">
            Pesquisar
          </span>
          <kbd className="hidden sm:inline-flex items-center gap-0.5 rounded bg-[var(--color-border)] px-1.5 py-0.5 text-[10px] font-mono text-[var(--color-text-muted)]">
            ⌘K
          </kbd>
        </button>
        <Link
          href="/dashboard/notifications"
          aria-label="Notificações"
          className={cn(
            "flex size-9 items-center justify-center rounded-md",
            "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] transition-colors",
          )}
        >
          <Bell className="size-4" aria-hidden="true" />
        </Link>
        <ThemeToggle />
      </div>
    </header>
  );
}
