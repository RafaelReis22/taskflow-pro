"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import {
  LayoutDashboard,
  FolderKanban,
  CalendarDays,
  Bell,
  Settings,
  Webhook,
  Download,
  Users,
  CreditCard,
  Shield,
  LogOut,
  ChevronRight,
  Key,
  Lock,
  ShieldCheck,
  UserCircle,
  Building2,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { Avatar } from "@/components/ui/avatar";
import { Tooltip, TooltipProvider } from "@/components/ui/tooltip";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useAuthStore } from "@/store/auth";
import { useNotificationStore, useNotificationPolling } from "@/hooks/useNotificationPolling";
import { apiClient } from "@/lib/api/axios";
import { useRouter } from "next/navigation";

const navItems = [
  { href: "/dashboard", icon: LayoutDashboard, label: "Início", exact: true },
  { href: "/dashboard/projects", icon: FolderKanban, label: "Projetos" },
  { href: "/dashboard/calendar", icon: CalendarDays, label: "Calendário" },
  { href: "/dashboard/notifications", icon: Bell, label: "Notificações", badge: true },
  { href: "/dashboard/members", icon: Users, label: "Membros" },
  { href: "/dashboard/settings", icon: Settings, label: "Configurações" },
  { href: "/dashboard/settings/api-keys", icon: Key, label: "API Keys" },
  { href: "/dashboard/webhooks", icon: Webhook, label: "Webhooks" },
  { href: "/dashboard/exports", icon: Download, label: "Exportações" },
  { href: "/dashboard/billing", icon: CreditCard, label: "Assinatura" },
  { href: "/dashboard/privacy", icon: Shield, label: "Privacidade" },
];

export function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user } = useCurrentUser();
  const authUser = useAuthStore((s) => s.user);
  const isOwner = authUser?.role === "OWNER";
  const unreadCount = useNotificationStore((s) => s.unreadCount);

  useNotificationPolling();

  async function handleLogout() {
    try {
      await apiClient.post("/auth/logout", {});
    } finally {
      router.push("/auth/login");
      router.refresh();
    }
  }

  function isActive(href: string, exact = false) {
    if (exact) return pathname === href;
    return pathname.startsWith(href);
  }

  return (
    <TooltipProvider>
      <nav
        className="flex h-full flex-col border-r border-[var(--color-border)] bg-[var(--color-surface)] w-[220px] shrink-0"
        aria-label="Navegação principal"
      >
        {/* Logo */}
        <div className="flex items-center gap-2.5 px-4 py-5 border-b border-[var(--color-border)]">
          <div className="size-7 rounded-lg bg-[var(--color-accent)] flex items-center justify-center shrink-0">
            <span className="text-xs font-bold text-white">TF</span>
          </div>
          <span className="font-semibold text-[var(--color-text)] text-sm tracking-tight truncate">
            TaskFlow Pro
          </span>
        </div>

        {/* Nav links */}
        <div className="flex-1 overflow-y-auto px-3 py-4 space-y-0.5">
          {navItems.map(({ href, icon: Icon, label, exact, badge }) => {
            const active = isActive(href, exact);
            const showBadge = badge && unreadCount > 0;
            return (
              <Link
                key={href}
                href={href}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all duration-100",
                  active
                    ? "bg-[var(--color-accent)]/10 text-[var(--color-accent)]"
                    : "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)]"
                )}
              >
                <span className="relative shrink-0">
                  <Icon className="size-4" aria-hidden="true" />
                  {showBadge && (
                    <span className="absolute -top-1 -right-1 flex size-4 items-center justify-center rounded-full bg-red-500 text-[9px] font-bold text-white">
                      {unreadCount > 9 ? "9+" : unreadCount}
                    </span>
                  )}
                </span>
                {label}
                {active && (
                  <ChevronRight className="ml-auto size-3 opacity-60" aria-hidden="true" />
                )}
              </Link>
            );
          })}
          <Link
            href="/dashboard/settings/security"
            aria-current={pathname.startsWith("/dashboard/settings/security") ? "page" : undefined}
            className={cn(
              "group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all duration-100",
              pathname.startsWith("/dashboard/settings/security")
                ? "bg-[var(--color-accent)]/10 text-[var(--color-accent)]"
                : "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)]"
            )}
          >
            <ShieldCheck className="size-4 shrink-0" aria-hidden="true" />
            Segurança
            {pathname.startsWith("/dashboard/settings/security") && (
              <ChevronRight className="ml-auto size-3 opacity-60" aria-hidden="true" />
            )}
          </Link>
          {isOwner && (
            <>
              <Link
                href="/dashboard/settings/organization"
                aria-current={pathname.startsWith("/dashboard/settings/organization") ? "page" : undefined}
                className={cn(
                  "group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all duration-100",
                  pathname.startsWith("/dashboard/settings/organization")
                    ? "bg-[var(--color-accent)]/10 text-[var(--color-accent)]"
                    : "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)]"
                )}
              >
                <Building2 className="size-4 shrink-0" aria-hidden="true" />
                Organização
                {pathname.startsWith("/dashboard/settings/organization") && (
                  <ChevronRight className="ml-auto size-3 opacity-60" aria-hidden="true" />
                )}
              </Link>
              <Link
                href="/dashboard/settings/sso"
                aria-current={pathname.startsWith("/dashboard/settings/sso") ? "page" : undefined}
                className={cn(
                  "group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all duration-100",
                  pathname.startsWith("/dashboard/settings/sso")
                    ? "bg-[var(--color-accent)]/10 text-[var(--color-accent)]"
                    : "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)]"
                )}
              >
                <Lock className="size-4 shrink-0" aria-hidden="true" />
                SSO
                {pathname.startsWith("/dashboard/settings/sso") && (
                  <ChevronRight className="ml-auto size-3 opacity-60" aria-hidden="true" />
                )}
              </Link>
            </>
          )}
        </div>

        {/* Perfil do usuário */}
        <div className="border-t border-[var(--color-border)] p-3">
          <div className="flex items-center gap-3 rounded-lg px-2 py-2">
            <Link href="/dashboard/profile" aria-label="Meu perfil">
              <Avatar src={user?.avatarUrl} name={user?.name} size="sm" />
            </Link>
            <div className="flex-1 min-w-0">
              <Link
                href="/dashboard/profile"
                className="text-sm font-medium text-[var(--color-text)] truncate hover:text-[var(--color-accent)] transition-colors block"
              >
                {user?.name ?? "…"}
              </Link>
              <p className="text-xs text-[var(--color-text-muted)] truncate">
                {user?.email ?? ""}
              </p>
            </div>
            <div className="flex gap-1">
              <Tooltip content="Perfil" side="right">
                <Link
                  href="/dashboard/profile"
                  className="shrink-0 p-1.5 rounded-md text-[var(--color-text-muted)] hover:text-[var(--color-accent)] hover:bg-[var(--color-surface-raised)] transition-colors"
                  aria-label="Meu perfil"
                >
                  <UserCircle className="size-4" />
                </Link>
              </Tooltip>
              <Tooltip content="Sair" side="right">
                <button
                  onClick={handleLogout}
                  className="shrink-0 p-1.5 rounded-md text-[var(--color-text-muted)] hover:text-red-600 hover:bg-red-50 dark:hover:bg-red-950 transition-colors"
                  aria-label="Sair"
                >
                  <LogOut className="size-4" />
                </button>
              </Tooltip>
            </div>
          </div>
        </div>
      </nav>
    </TooltipProvider>
  );
}
