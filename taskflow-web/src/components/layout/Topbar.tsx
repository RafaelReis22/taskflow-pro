"use client";

import { Bell, Search } from "lucide-react";
import Link from "next/link";
import { cn } from "@/lib/utils";
import { ThemeToggle } from "@/components/theme/ThemeToggle";

interface TopbarProps {
  title?: string;
  children?: React.ReactNode;
}

function triggerSearch() {
  window.dispatchEvent(
    new KeyboardEvent("keydown", { key: "k", metaKey: true, bubbles: true })
  );
}

export function Topbar({ title, children }: TopbarProps) {
  return (
    <header className="flex h-14 shrink-0 items-center gap-4 border-b border-[var(--color-border)] bg-[var(--color-surface)] px-6">
      {title && (
        <h1 className="text-base font-semibold text-[var(--color-text)]">
          {title}
        </h1>
      )}
      {children}
      <div className="ml-auto flex items-center gap-2">
        <button
          onClick={triggerSearch}
          className={cn(
            "flex items-center gap-2 h-9 px-3 rounded-lg text-sm",
            "text-[var(--color-text-muted)] bg-[var(--color-surface-raised)] border border-[var(--color-border)]",
            "hover:border-[var(--color-text-muted)] transition-colors"
          )}
          aria-label="Buscar"
        >
          <Search className="size-3.5" aria-hidden="true" />
          <span className="hidden sm:inline text-xs">Buscar...</span>
          <kbd className="hidden sm:inline-flex items-center gap-0.5 rounded bg-[var(--color-border)] px-1.5 py-0.5 text-[10px] font-mono text-[var(--color-text-muted)]">
            ⌘K
          </kbd>
        </button>
        <Link
          href="/dashboard/notifications"
          aria-label="Notificações"
          className={cn(
            "flex size-9 items-center justify-center rounded-lg",
            "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] transition-colors"
          )}
        >
          <Bell className="size-4" aria-hidden="true" />
        </Link>
        <ThemeToggle />
      </div>
    </header>
  );
}
