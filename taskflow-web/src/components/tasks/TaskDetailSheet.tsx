"use client";

import { useEffect, useRef } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { TaskComments } from "./TaskComments";
import { TaskAttachments } from "./TaskAttachments";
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
  status: z.enum(["TODO", "IN_PROGRESS", "IN_REVIEW", "DONE"]),
  priority: z.enum(["LOW", "MEDIUM", "HIGH", "URGENT"]),
  dueDate: z.string().optional(),
  assigneeId: z.string().optional(),
});
type FormData = z.infer<typeof schema>;

const statusOptions: { value: TaskStatus; label: string }[] = [
  { value: "TODO", label: "A fazer" },
  { value: "IN_PROGRESS", label: "Em progresso" },
  { value: "IN_REVIEW", label: "Em revisão" },
  { value: "DONE", label: "Concluído" },
];

const priorityOptions: { value: TaskPriority; label: string }[] = [
  { value: "LOW", label: "Baixa" },
  { value: "MEDIUM", label: "Média" },
  { value: "HIGH", label: "Alta" },
  { value: "URGENT", label: "Urgente" },
];

const selectClass =
  "flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]";

interface TaskDetailSheetProps {
  task: Task | null;
  orgId: string;
  projectId: string;
  onClose: () => void;
}

export function TaskDetailSheet({ task, orgId, projectId, onClose }: TaskDetailSheetProps) {
  const qc = useQueryClient();

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  const { data: members } = useQuery({
    queryKey: ["project-members", orgId, projectId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: ProjectMember[] }>(
        `/organizations/${orgId}/projects/${projectId}/members`
      );
      return res.data.data;
    },
    enabled: !!task,
  });

  const initializedTaskId = useRef<string | null>(null);

  useEffect(() => {
    // Depende também de members: um <select> nativo só marca uma option
    // como selecionada se ela já existir no DOM no momento do reset — sem
    // isso, o reset rodava antes da lista de membros carregar e o campo
    // sempre voltava pra "Não atribuído" visualmente. A ref garante que só
    // reseta uma vez por abertura de tarefa — sem ela, qualquer re-render
    // que troque a referência de `members` reseta o formulário de novo e
    // apaga a edição que o usuário acabou de fazer.
    if (task && members && initializedTaskId.current !== task.id) {
      initializedTaskId.current = task.id;
      reset({
        title: task.title,
        description: task.description ?? "",
        status: task.status,
        priority: task.priority,
        dueDate: task.dueDate ?? "",
        assigneeId: task.assigneeId ?? "",
      });
    }
    if (!task) {
      initializedTaskId.current = null;
    }
  }, [task, members, reset]);

  const updateMutation = useMutation({
    mutationFn: async (body: FormData) => {
      const { assigneeId, ...rest } = body;
      const res = await apiClient.put<Task>(
        `/organizations/${orgId}/projects/${projectId}/tasks/${task!.id}`,
        { ...rest, assigneeId: assigneeId || undefined, unassign: !assigneeId }
      );
      return res.data;
    },
    onSuccess: () => {
      toast.success("Tarefa atualizada");
      qc.invalidateQueries({ queryKey: ["tasks", orgId, projectId] });
      // Query separada da tela de Início ("minhas tarefas") — sem isso,
      // atribuir/desatribuir ou mudar status por aqui só refletia lá
      // depois de recarregar a página.
      qc.invalidateQueries({ queryKey: ["tasks", "my", orgId] });
      onClose();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <Dialog open={!!task} onOpenChange={(v) => !v && onClose()}>
      <DialogContent
        className="max-w-2xl max-h-[90vh] overflow-y-auto"
        title="Detalhes da tarefa"
      >
        {task && (
          <div className="space-y-6">
            <form
              onSubmit={handleSubmit((d) => updateMutation.mutateAsync(d))}
              className="space-y-4"
            >
              <div className="space-y-1.5">
                <Label htmlFor="detail-title" required>
                  Título
                </Label>
                <Input
                  id="detail-title"
                  placeholder="Resumo da tarefa"
                  error={errors.title?.message}
                  {...register("title")}
                />
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="detail-description">Descrição</Label>
                <Textarea
                  id="detail-description"
                  placeholder="Descreva os detalhes da tarefa…"
                  rows={4}
                  {...register("description")}
                />
              </div>

              <div className="grid grid-cols-3 gap-4">
                <div className="space-y-1.5">
                  <Label htmlFor="detail-status">Status</Label>
                  <select id="detail-status" {...register("status")} className={selectClass}>
                    {statusOptions.map((o) => (
                      <option key={o.value} value={o.value}>
                        {o.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="detail-priority">Prioridade</Label>
                  <select id="detail-priority" {...register("priority")} className={selectClass}>
                    {priorityOptions.map((o) => (
                      <option key={o.value} value={o.value}>
                        {o.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="detail-due">Prazo</Label>
                  <Input id="detail-due" type="date" {...register("dueDate")} />
                </div>
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="detail-assignee">Responsável</Label>
                <select id="detail-assignee" {...register("assigneeId")} className={selectClass}>
                  <option value="">Não atribuído</option>
                  {members?.map((m) => (
                    <option key={m.userId} value={m.userId}>
                      {m.firstName} {m.lastName}
                    </option>
                  ))}
                </select>
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t border-[var(--color-border)]">
                <Button type="button" variant="ghost" onClick={onClose}>
                  Cancelar
                </Button>
                <Button type="submit" loading={isSubmitting} disabled={!isDirty}>
                  Salvar alterações
                </Button>
              </div>
            </form>

            <div className="border-t border-[var(--color-border)] pt-4">
              <TaskAttachments orgId={orgId} taskId={task.id} />
            </div>

            <div className="border-t border-[var(--color-border)] pt-4">
              <TaskComments orgId={orgId} projectId={projectId} taskId={task.id} />
            </div>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}
