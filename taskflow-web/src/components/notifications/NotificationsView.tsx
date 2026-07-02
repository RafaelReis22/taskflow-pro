"use client";

import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Bell, CheckCheck } from "lucide-react";
import { toast } from "sonner";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { formatRelative, getErrorMessage } from "@/lib/utils";
import type { Notification } from "@/lib/types";

const typeLabels: Record<Notification["type"], { label: string; variant: "info" | "success" | "warning" | "muted" }> = {
  TASK_ASSIGNED: { label: "Tarefa atribuída", variant: "info" },
  TASK_MENTIONED: { label: "Você foi mencionado", variant: "info" },
  TASK_DUE_SOON: { label: "Tarefa vencendo", variant: "warning" },
  TASK_OVERDUE: { label: "Tarefa atrasada", variant: "warning" },
  TASK_COMPLETED: { label: "Tarefa concluída", variant: "success" },
  COMMENT_ADDED: { label: "Novo comentário", variant: "success" },
  PROJECT_INVITATION: { label: "Convite de projeto", variant: "info" },
  ORGANIZATION_INVITATION: { label: "Convite de organização", variant: "info" },
  WEBHOOK_FAILED: { label: "Webhook falhou", variant: "warning" },
  EXPORT_READY: { label: "Exportação pronta", variant: "success" },
};

export function NotificationsView() {
  const qc = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ["notifications"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Notification[] }>("/notifications");
      return res.data.data;
    },
  });

  const readAllMutation = useMutation({
    mutationFn: async () => {
      await apiClient.put("/notifications/read-all", {});
    },
    onSuccess: () => {
      toast.success("Todas as notificações foram marcadas como lidas");
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const readOneMutation = useMutation({
    mutationFn: async (id: string) => {
      await apiClient.put(`/notifications/${id}/read`, {});
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });

  const unreadCount = data?.filter((n) => !n.read).length ?? 0;

  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-2xl">
      <div className="relative flex items-center justify-between overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <div className="relative">
          <h2 className="text-xl font-bold text-[var(--color-text)]">Notificações</h2>
          {unreadCount > 0 && (
            <p className="text-sm text-[var(--color-text-muted)]">
              {unreadCount} não lida{unreadCount !== 1 ? "s" : ""}
            </p>
          )}
        </div>
        {unreadCount > 0 && (
          <Button
            variant="ghost"
            size="sm"
            onClick={() => readAllMutation.mutate()}
            loading={readAllMutation.isPending}
            className="relative"
          >
            <CheckCheck className="size-4" />
            Marcar todas como lidas
          </Button>
        )}
      </div>

      {!data?.length ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <Bell className="size-10 text-[var(--color-text-muted)] mb-4" aria-hidden="true" />
          <h3 className="text-base font-semibold text-[var(--color-text)]">Tudo em dia</h3>
          <p className="mt-1 text-sm text-[var(--color-text-muted)]">
            Nenhuma notificação por enquanto.
          </p>
        </div>
      ) : (
        <Card elevated>
          <ul className="divide-y divide-[var(--color-border)]">
            {data.map((notification) => {
              const meta = typeLabels[notification.type];
              return (
                <li key={notification.id}>
                  <button
                    className={`w-full flex items-start gap-4 px-5 py-4 text-left hover:bg-[var(--color-surface-raised)] transition-colors ${
                      !notification.read ? "bg-[var(--color-accent)]/5" : ""
                    }`}
                    onClick={() =>
                      !notification.read && readOneMutation.mutate(notification.id)
                    }
                  >
                    <div
                      className={`mt-0.5 size-2 rounded-full shrink-0 ${
                        notification.read
                          ? "bg-transparent"
                          : "bg-[var(--color-accent)]"
                      }`}
                      aria-hidden="true"
                    />
                    <div className="flex-1 min-w-0 space-y-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <p className="text-sm font-medium text-[var(--color-text)]">
                          {notification.title}
                        </p>
                        <Badge variant={meta.variant}>{meta.label}</Badge>
                      </div>
                      <p className="text-sm text-[var(--color-text-muted)]">
                        {notification.message}
                      </p>
                      <p className="text-xs text-[var(--color-text-muted)]">
                        {formatRelative(notification.createdAt)}
                      </p>
                    </div>
                  </button>
                </li>
              );
            })}
          </ul>
        </Card>
      )}
    </div>
  );
}
