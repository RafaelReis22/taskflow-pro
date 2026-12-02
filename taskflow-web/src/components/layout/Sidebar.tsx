"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { LogOut, UserCircle } from "lucide-react";
import { cn } from "@/lib/utils";
import { Avatar, avatarColor } from "@/components/ui/avatar";
import { Tooltip, TooltipProvider } from "@/components/ui/tooltip";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useMembers, useProjects, useSubscription } from "@/hooks/useOrgData";
import { useAuthStore } from "@/store/auth";
import { useNotificationStore, useNotificationPolling } from "@/hooks/useNotificationPolling";
import { apiClient } from "@/lib/api/axios";

interface NavItem {
  href: string;
  label: string;
  /** Só ativo na rota exata (sem subpáginas). */
  exact?: boolean;
  ownerOnly?: boolean;
  badge?: boolean;
}

const sections: { title: string; items: NavItem[] }[] = [
  {
    title: "Planejamento",
    items: [
      { href: "/dashboard", label: "Início", exact: true },
      { href: "/dashboard/projects", label: "Todos os projetos", exact: true },
      { href: "/dashboard/calendar", label: "Calendário" },
      { href: "/dashboard/notifications", label: "Notificações", badge: true },
    ],
  },
  {
    title: "Equipe",
    items: [
      { href: "/dashboard/members", label: "Membros" },
      { href: "/dashboard/settings/security", label: "Segurança" },
      { href: "/dashboard/settings/organization", label: "Organização", ownerOnly: true },
      { href: "/dashboard/settings/sso", label: "SSO", ownerOnly: true },
    ],
  },
  {
    title: "Configurações",
    items: [
      { href: "/dashboard/settings", label: "Geral", exact: true },
      { href: "/dashboard/settings/api-keys", label: "API Keys" },
      { href: "/dashboard/webhooks", label: "Webhooks" },
      { href: "/dashboard/exports", label: "Exportações" },
      { href: "/dashboard/billing", label: "Assinatura" },
      { href: "/dashboard/privacy", label: "Privacidade" },
    ],
  },
];

const MAX_PROJECTS = 6;

const linkClass = (active: boolean) =>
  cn(
    "flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-[15px] transition-colors duration-100",
    active
      ? "bg-[var(--color-surface-raised)] font-bold text-[var(--color-text)]"
      : "text-[var(--color-text)] hover:bg-[var(--color-surface-raised)]"
  );

function SectionTitle({ children }: { children: React.ReactNode }) {
  return (
    <h2 className="px-2.5 pb-1 pt-5 text-[13px] font-semibold text-[var(--color-text-muted)] first:pt-1">
      {children}
    </h2>
  );
}

function PlanCard() {
  const { data: subscription } = useSubscription();
  const { data: members } = useMembers();
  if (!subscription || !members) return null;

  const unlimited = subscription.maxMembers === -1;
  const usage = unlimited
    ? `${members.length} membro${members.length === 1 ? "" : "s"} · sem limite`
    : `${members.length} de ${subscription.maxMembers} membros`;

  return (
    <Link
      href="/dashboard/billing"
      className="mx-3 mb-3 block rounded-xl bg-[var(--color-surface-raised)] px-3.5 py-3 hover:bg-[var(--color-border)] transition-colors"
    >
      <span className="block text-sm font-bold text-[var(--color-text)]">
        Plano {subscription.planDisplayName}
      </span>
      <span className="block text-[13px] text-[var(--color-text-muted)]">{usage}</span>
    </Link>
  );
}

export function Sidebar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user } = useCurrentUser();
  const isOwner = useAuthStore((s) => s.user?.role === "OWNER");
  const unreadCount = useNotificationStore((s) => s.unreadCount);
  const { data: projects = [] } = useProjects();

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
    return exact ? pathname === href : pathname.startsWith(href);
  }

  const visibleProjects = projects.filter((p) => p.status !== "ARCHIVED");

  return (
    <TooltipProvider>
      <nav
        className="flex h-full w-[240px] shrink-0 flex-col border-r border-[var(--color-border)] bg-[var(--color-surface)]"
        aria-label="Navegação principal"
      >
        <div className="flex items-center gap-2.5 px-4 py-4">
          <div className="flex size-7 shrink-0 gap-[3px] rounded-md bg-[var(--color-accent)] p-[5px]" aria-hidden="true">
            <span className="flex-1 rounded-sm bg-white" />
            <span className="h-3/5 flex-1 rounded-sm bg-white" />
          </div>
          <span className="truncate text-base font-bold tracking-tight text-[var(--color-accent)]">
            TaskFlow Pro
          </span>
        </div>

        <div className="flex-1 overflow-y-auto px-2 pb-4">
          {sections.slice(0, 1).map((section) => (
            <NavSection
              key={section.title}
              title={section.title}
              items={section.items}
              isActive={isActive}
              unreadCount={unreadCount}
              isOwner={isOwner}
            />
          ))}

          {visibleProjects.length > 0 && (
            <>
              <SectionTitle>Projetos</SectionTitle>
              <ul>
                {visibleProjects.slice(0, MAX_PROJECTS).map((p) => {
                  const href = `/dashboard/projects/${p.id}`;
                  const active = isActive(href);
                  return (
                    <li key={p.id}>
                      <Link href={href} aria-current={active ? "page" : undefined} className={linkClass(active)}>
                        <span
                          className="size-2.5 shrink-0 rounded-[3px]"
                          style={{ backgroundColor: avatarColor(p.name) }}
                          aria-hidden="true"
                        />
                        <span className="truncate">{p.name}</span>
                      </Link>
                    </li>
                  );
                })}
              </ul>
              {visibleProjects.length > MAX_PROJECTS && (
                <Link
                  href="/dashboard/projects"
                  className="block px-2.5 py-1.5 text-[13px] font-semibold text-[var(--color-accent)] hover:underline"
                >
                  Ver todos ({visibleProjects.length})
                </Link>
              )}
            </>
          )}

          {sections.slice(1).map((section) => (
            <NavSection
              key={section.title}
              title={section.title}
              items={section.items}
              isActive={isActive}
              unreadCount={unreadCount}
              isOwner={isOwner}
            />
          ))}
        </div>

        <PlanCard />

        <div className="border-t border-[var(--color-border)] p-3">
          <div className="flex items-center gap-3 rounded-lg px-2 py-1.5">
            <Link href="/dashboard/profile" aria-label="Meu perfil">
              <Avatar src={user?.avatarUrl} name={user?.name} size="sm" />
            </Link>
            <div className="min-w-0 flex-1">
              <Link
                href="/dashboard/profile"
                className="block truncate text-sm font-semibold text-[var(--color-text)] hover:text-[var(--color-accent)]"
              >
                {user?.name ?? "…"}
              </Link>
              <p className="truncate text-xs text-[var(--color-text-muted)]">{user?.email ?? ""}</p>
            </div>
            <div className="flex gap-0.5">
              <Tooltip content="Perfil" side="right">
                <Link
                  href="/dashboard/profile"
                  className="rounded-md p-1.5 text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)]"
                  aria-label="Meu perfil"
                >
                  <UserCircle className="size-4" />
                </Link>
              </Tooltip>
              <Tooltip content="Sair" side="right">
                <button
                  type="button"
                  onClick={handleLogout}
                  className="rounded-md p-1.5 text-[var(--color-text-muted)] hover:bg-[var(--color-due-late-bg)] hover:text-[var(--color-due-late-fg)]"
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

function NavSection({
  title,
  items,
  isActive,
  unreadCount,
  isOwner,
}: {
  title: string;
  items: NavItem[];
  isActive: (href: string, exact?: boolean) => boolean;
  unreadCount: number;
  isOwner: boolean;
}) {
  return (
    <>
      <SectionTitle>{title}</SectionTitle>
      <ul>
        {items
          .filter((item) => !item.ownerOnly || isOwner)
          .map((item) => {
            const active = isActive(item.href, item.exact);
            return (
              <li key={item.href}>
                <Link href={item.href} aria-current={active ? "page" : undefined} className={linkClass(active)}>
                  {item.label}
                  {item.badge && unreadCount > 0 && (
                    <span
                      className="ml-auto rounded-full bg-[var(--color-accent)] px-1.5 text-[11px] font-bold leading-5 text-white"
                      aria-label={`${unreadCount} não lidas`}
                    >
                      {unreadCount > 9 ? "9+" : unreadCount}
                    </span>
                  )}
                </Link>
              </li>
            );
          })}
      </ul>
    </>
  );
}
