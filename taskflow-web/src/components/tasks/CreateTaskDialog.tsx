"use client";

import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";
import type { Task, TaskStatus, TaskPriority } from "@/lib/types";

interface ProjectMember {
  userId: string;
  firstName: string;
  lastName: string;
}

const schema = z.object({
  title: z.string().min(2, "Título muito curto").max(200),
  description: z.string().max(2000).optional(),
  priority: z.enum(["LOW", "MEDIUM", "HIGH", "URGENT"]).default("MEDIUM"),
  dueDate: z.string().optional(),
  assigneeId: z.string().optional(),
});
type FormData = z.infer<typeof schema>;

interface CreateTaskDialogProps {
  open: boolean;
  orgId: string;
  projectId: string;
  defaultStatus: TaskStatus;
  onClose: () => void;
}

const priorityOptions: { value: TaskPriority; label: string }[] = [
  { value: "LOW", label: "Baixa" },
  { value: "MEDIUM", label: "Média" },
  { value: "HIGH", label: "Alta" },
  { value: "URGENT", label: "Urgente" },
];

export function CreateTaskDialog({
  open,
  orgId,
  projectId,
  defaultStatus,
  onClose,
}: CreateTaskDialogProps) {
  const qc = useQueryClient();

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  const { data: members } = useQuery({
    queryKey: ["project-members", orgId, projectId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: ProjectMember[] }>(
        `/organizations/${orgId}/projects/${projectId}/members`
      );
      return res.data.data;
    },
    enabled: open,
  });

  const mutation = useMutation({
    mutationFn: async (body: FormData) => {
      const res = await apiClient.post<Task>(
        `/organizations/${orgId}/projects/${projectId}/tasks`,
        { ...body, assigneeId: body.assigneeId || undefined, status: defaultStatus }
      );
      return res.data;
    },
    onSuccess: () => {
      toast.success("Tarefa criada");
      qc.invalidateQueries({ queryKey: ["tasks", orgId, projectId] });
      // Query separada da tela de Início ("minhas tarefas") — sem isso,
      // atribuir a tarefa a si mesmo só aparecia lá depois de recarregar
      // a página, já que as duas queries não compartilham chave.
      qc.invalidateQueries({ queryKey: ["tasks", "my", orgId] });
      reset();
      onClose();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const statusLabels: Record<TaskStatus, string> = {
    TODO: "A fazer",
    IN_PROGRESS: "Em progresso",
    IN_REVIEW: "Em revisão",
    DONE: "Concluído",
  };

  return (
    <Dialog open={open} onOpenChange={(v) => !v && onClose()}>
      <DialogContent
        title="Nova tarefa"
        description={`Adicionando em: ${statusLabels[defaultStatus]}`}
      >
        <form onSubmit={handleSubmit((d) => mutation.mutateAsync(d))} className="space-y-4">
          <div className="space-y-1.5">
            <Label htmlFor="task-title" required>
              Título
            </Label>
            <Input
              id="task-title"
              placeholder="Resumo da tarefa"
              error={errors.title?.message}
              {...register("title")}
            />
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="task-description">Descrição</Label>
            <Textarea
              id="task-description"
              placeholder="Detalhes da tarefa..."
              {...register("description")}
            />
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <Label htmlFor="task-priority">Prioridade</Label>
              <select
                id="task-priority"
                {...register("priority")}
                className="flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]"
              >
                {priorityOptions.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="task-due">Prazo</Label>
              <Input
                id="task-due"
                type="date"
                {...register("dueDate")}
              />
            </div>
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="task-assignee">Responsável</Label>
            <select
              id="task-assignee"
              {...register("assigneeId")}
              className="flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]"
            >
              <option value="">Não atribuído</option>
              {members?.map((m) => (
                <option key={m.userId} value={m.userId}>
                  {m.firstName} {m.lastName}
                </option>
              ))}
            </select>
          </div>

          <div className="flex gap-2 justify-end pt-2">
            <Button type="button" variant="ghost" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" loading={isSubmitting}>
              Criar tarefa
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
