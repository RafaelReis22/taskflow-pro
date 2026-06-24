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
import type { Project, Task, Notification } from "@/lib/types";

interface StatsCardProps {
  icon: React.ElementType;
  label: string;
  value: number | string;
  href: string;
  accent?: boolean;
}

function StatsCard({ icon: Icon, label, value, href, accent }: StatsCardProps) {
  return (
    <Link href={href} className="block">
      <Card
        interactive
        className="relative overflow-hidden"
        elevated
      >
        <CardContent className="flex items-center gap-4 py-5">
          <div
            className={`size-11 rounded-xl flex items-center justify-center ${
              accent
                ? "bg-[var(--color-accent)] text-white"
                : "bg-[var(--color-surface-raised)] text-[var(--color-text-muted)]"
            }`}
          >
            <Icon className="size-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-2xl font-bold tabular-nums text-[var(--color-text)]">
              {value}
            </p>
            <p className="text-xs text-[var(--color-text-muted)]">{label}</p>
          </div>
          <ArrowRight className="ml-auto size-4 text-[var(--color-text-muted)]" aria-hidden="true" />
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
      const res = await apiClient.get<{ content: Project[] }>(
        `/organizations/${orgId}/projects?size=5&status=ACTIVE`
      );
      return res.data;
    },
    enabled: !!orgId,
  });

  const { data: myTasks, isLoading: loadingTasks } = useQuery({
    queryKey: ["tasks", "my", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ content: Task[] }>(
        `/organizations/${orgId}/tasks/my?size=5&status=TODO,IN_PROGRESS`
      );
      return res.data;
    },
    enabled: !!orgId,
  });

  const { data: notifications } = useQuery({
    queryKey: ["notifications", "unread"],
    queryFn: async () => {
      const res = await apiClient.get<{ content: Notification[]; totalElements: number }>(
        `/notifications?read=false&size=5`
      );
      return res.data;
    },
  });

  const isLoading = loadingProjects || loadingTasks;

  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="space-y-8 max-w-5xl">
      <div>
        <h2 className="text-2xl font-bold text-[var(--color-text)]">
          Olá, {user?.name?.split(" ")[0] ?? "…"} 👋
        </h2>
        <p className="mt-1 text-[var(--color-text-muted)]">
          Aqui está um resumo do que está acontecendo hoje.
        </p>
      </div>

      {/* Métricas */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatsCard
          icon={FolderKanban}
          label="Projetos ativos"
          value={projects?.content?.length ?? 0}
          href="/dashboard/projects"
          accent
        />
        <StatsCard
          icon={CheckSquare}
          label="Minhas tarefas"
          value={myTasks?.content?.length ?? 0}
          href="/dashboard/projects"
        />
        <StatsCard
          icon={Bell}
          label="Notificações"
          value={notifications?.totalElements ?? 0}
          href="/dashboard/notifications"
        />
        <StatsCard
          icon={Users}
          label="Organização"
          value={currentOrg?.name ?? "—"}
          href="/dashboard/settings"
        />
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
          {projects?.content?.length ? (
            <ul className="divide-y divide-[var(--color-border)]">
              {projects.content.map((project) => (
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
                      <p className="text-xs text-[var(--color-text-muted)]">
                        {project.taskCount} tarefas
                      </p>
                    </div>
                    <Badge variant="success">Ativo</Badge>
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
          {myTasks?.content?.length ? (
            <ul className="divide-y divide-[var(--color-border)]">
              {myTasks.content.map((task) => (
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
