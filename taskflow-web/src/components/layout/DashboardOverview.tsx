"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { FolderKanban, CheckSquare, Bell, Users, ArrowRight } from "lucide-react";
import { Card, CardContent } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useOrgStore } from "@/store/org";
import { formatRelative } from "@/lib/utils";
import type { Project, Task } from "@/lib/types";

interface StatsCardProps {
  icon: React.ElementType;
  label: string;
  value: number | string;
  href: string;
  glow: string;
  tint: string;
  tintBg: string;
  className?: string;
}

function StatsCard({ icon: Icon, label, value, href, glow, tint, tintBg, className }: StatsCardProps) {
  return (
    <Link href={href} className={`block group ${className ?? ""}`}>
      <Card interactive className="relative h-full overflow-hidden" elevated>
        {/* Linha de acento no topo + glow que aparece no hover — mesma
            linguagem visual dos cards de feature da landing page, só que
            mais contida (isto é uma tela de trabalho, não uma vitrine). */}
        <div className="absolute inset-x-0 top-0 h-0.5" style={{ background: glow }} aria-hidden="true" />
        <div
          className="pointer-events-none absolute -right-8 -top-8 h-24 w-24 rounded-full opacity-0 blur-2xl transition-opacity duration-300 group-hover:opacity-20"
          style={{ background: glow }}
          aria-hidden="true"
        />
        <CardContent className="relative flex items-center gap-4 py-5">
          <div className={`size-11 rounded-xl flex items-center justify-center ${tintBg} ${tint}`}>
            <Icon className="size-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-2xl font-bold tabular-nums text-[var(--color-text)]">
              {value}
            </p>
            <p className="text-xs text-[var(--color-text-muted)]">{label}</p>
          </div>
          <ArrowRight className="ml-auto size-4 text-[var(--color-text-muted)] transition-transform group-hover:translate-x-0.5" aria-hidden="true" />
        </CardContent>
      </Card>
    </Link>
  );
}

export function DashboardOverview() {
  const { user } = useCurrentUser();
  const currentOrg = useOrgStore((s) => s.currentOrg);
  const orgId = currentOrg?.id;

  const { data: projects, isLoading: loadingProjects } = useQuery({
    queryKey: ["projects", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Project[] }>(
        `/organizations/${orgId}/projects`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const { data: myTasks, isLoading: loadingTasks } = useQuery({
    queryKey: ["tasks", "my", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Task[] }>(
        `/organizations/${orgId}/tasks/my?size=5&status=TODO,IN_PROGRESS`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const { data: unreadCount } = useQuery({
    queryKey: ["notifications", "unread-count"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: { count: number } }>(
        `/notifications/unread-count`
      );
      return res.data.data.count;
    },
  });

  const isLoading = loadingProjects || loadingTasks;
  const totalProjects = projects?.length ?? 0;
  const activeProjects = projects?.filter((p) => p.status === "ACTIVE").length ?? 0;
  const activeRatio = totalProjects > 0 ? activeProjects / totalProjects : 0;

  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="space-y-8 max-w-5xl">
      <div className="relative overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <h2 className="relative text-2xl font-bold text-[var(--color-text)]">
          Olá, {user?.name?.split(" ")[0] ?? "…"} 👋
        </h2>
        <p className="relative mt-1 text-[var(--color-text-muted)]">
          Aqui está um resumo do que está acontecendo hoje.
        </p>
      </div>

      {/* Métricas — layout assimétrico (hero + secundárias) em vez de 4
          cards idênticos em grid. O card principal mostra um anel de
          progresso de verdade (ativos vs. total), não só um número solto. */}
      <div className="grid grid-cols-1 gap-4 lg:grid-cols-[1.3fr_1fr]">
        <Link href="/dashboard/projects" className="block group">
          <Card interactive elevated className="relative h-full overflow-hidden">
            <div className="absolute inset-x-0 top-0 h-0.5" style={{ background: "var(--color-accent)" }} aria-hidden="true" />
            <div
              className="pointer-events-none absolute -right-10 -top-10 h-40 w-40 rounded-full opacity-0 blur-3xl transition-opacity duration-300 group-hover:opacity-25"
              style={{ background: "var(--color-accent)" }}
              aria-hidden="true"
            />
            <CardContent className="relative flex items-center gap-6 py-6">
              <div
                className="relative flex size-20 shrink-0 items-center justify-center rounded-full"
                style={{
                  background: `conic-gradient(var(--color-accent) ${activeRatio * 360}deg, var(--color-border) 0deg)`,
                }}
                aria-hidden="true"
              >
                <div className="flex size-[3.75rem] items-center justify-center rounded-full bg-[var(--color-surface)]">
                  <span className="text-lg font-bold tabular-nums text-[var(--color-text)]">
                    {activeProjects}
                  </span>
                </div>
              </div>
              <div className="flex-1">
                <p className="text-sm font-semibold text-[var(--color-text)]">Projetos ativos</p>
                <p className="text-xs text-[var(--color-text-muted)]">
                  {activeProjects} de {totalProjects} projeto{totalProjects !== 1 ? "s" : ""} no total
                </p>
                <div className="mt-3 flex gap-1" aria-hidden="true">
                  {(projects ?? []).slice(0, 12).map((p) => (
                    <span
                      key={p.id}
                      className="h-1.5 flex-1 min-w-[3px] rounded-full"
                      style={{ background: p.status === "ACTIVE" ? "var(--color-accent)" : "var(--color-border)" }}
                    />
                  ))}
                </div>
              </div>
              <ArrowRight className="size-4 shrink-0 text-[var(--color-text-muted)] transition-transform group-hover:translate-x-0.5" aria-hidden="true" />
            </CardContent>
          </Card>
        </Link>

        <div className="grid grid-cols-2 gap-4 lg:grid-rows-2">
          <StatsCard
            icon={CheckSquare}
            label="Minhas tarefas"
            value={myTasks?.length ?? 0}
            href="/dashboard/projects"
            glow="oklch(75% 0.18 85)"
            tint="text-amber-600 dark:text-amber-400"
            tintBg="bg-amber-500/10"
          />
          <StatsCard
            icon={Bell}
            label="Notificações"
            value={unreadCount ?? 0}
            href="/dashboard/notifications"
            glow="oklch(68% 0.19 20)"
            tint="text-rose-600 dark:text-rose-400"
            tintBg="bg-rose-500/10"
          />
          <StatsCard
            icon={Users}
            label="Organização"
            value={currentOrg?.name ?? "—"}
            href="/dashboard/settings"
            glow="oklch(72% 0.17 155)"
            tint="text-emerald-600 dark:text-emerald-400"
            tintBg="bg-emerald-500/10"
            className="col-span-2"
          />
        </div>
      </div>

      {/* Projetos recentes */}
      <section aria-labelledby="recent-projects-heading">
        <div className="flex items-center justify-between mb-3">
          <h3 id="recent-projects-heading" className="text-sm font-semibold text-[var(--color-text)]">
            Projetos recentes
          </h3>
          <Link
            href="/dashboard/projects"
            className="text-xs text-[var(--color-accent)] hover:underline underline-offset-4"
          >
            Ver todos
          </Link>
        </div>
        <Card elevated>
          {projects?.length ? (
            <ul className="divide-y divide-[var(--color-border)]">
              {projects.slice(0, 5).map((project) => (
                <li key={project.id}>
                  <Link
                    href={`/dashboard/projects/${project.id}`}
                    className="flex items-center gap-3 px-5 py-3.5 hover:bg-[var(--color-surface-raised)] transition-colors"
                  >
                    <div className="size-8 rounded-lg bg-[var(--color-accent)]/10 flex items-center justify-center shrink-0">
                      <FolderKanban className="size-4 text-[var(--color-accent)]" />
                    </div>
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-[var(--color-text)] truncate">
                        {project.name}
                      </p>
                    </div>
                    <Badge variant={project.status === "ACTIVE" ? "success" : "muted"}>
                      {project.status === "ACTIVE" ? "Ativo" : project.status === "ARCHIVED" ? "Arquivado" : "Concluído"}
                    </Badge>
                  </Link>
                </li>
              ))}
            </ul>
          ) : (
            <CardContent className="text-center py-10">
              <p className="text-sm text-[var(--color-text-muted)]">
                Nenhum projeto ativo ainda.
              </p>
              <Link
                href="/dashboard/projects"
                className="mt-2 inline-block text-sm text-[var(--color-accent)] hover:underline"
              >
                Criar primeiro projeto
              </Link>
            </CardContent>
          )}
        </Card>
      </section>

      {/* Minhas tarefas */}
      <section aria-labelledby="my-tasks-heading">
        <div className="flex items-center justify-between mb-3">
          <h3 id="my-tasks-heading" className="text-sm font-semibold text-[var(--color-text)]">
            Minhas tarefas pendentes
          </h3>
        </div>
        <Card elevated>
          {myTasks?.length ? (
            <ul className="divide-y divide-[var(--color-border)]">
              {myTasks.map((task) => (
                <li key={task.id}>
                  <div className="flex items-center gap-3 px-5 py-3.5">
                    <div className="size-2 rounded-full bg-[var(--color-accent)] shrink-0" aria-hidden="true" />
                    <div className="flex-1 min-w-0">
                      <p className="text-sm font-medium text-[var(--color-text)] truncate">
                        {task.title}
                      </p>
                      {task.dueDate && (
                        <p className="text-xs text-[var(--color-text-muted)]">
                          Vence {formatRelative(task.dueDate)}
                        </p>
                      )}
                    </div>
                  </div>
                </li>
              ))}
            </ul>
          ) : (
            <CardContent className="text-center py-10">
              <p className="text-sm text-[var(--color-text-muted)]">
                Nenhuma tarefa pendente. 🎉
              </p>
            </CardContent>
          )}
        </Card>
      </section>
    </div>
  );
}
