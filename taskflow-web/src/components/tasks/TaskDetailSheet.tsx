"use client";

import { useEffect, useRef, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Pencil, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { TaskComments } from "./TaskComments";
import { TaskAttachments } from "./TaskAttachments";
import { apiClient } from "@/lib/api/axios";
import { cn, getErrorMessage } from "@/lib/utils";
import {
  DUE_CHIP_CLASS,
  PRIORITY_DISPLAY,
  PRIORITY_OPTIONS,
  STATUS_LABEL,
  STATUS_OPTIONS,
  dueState,
  formatDueShort,
} from "@/lib/task-display";
import type { Task } from "@/lib/types";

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

const selectClass =
  "flex h-10 w-full rounded-md border border-[var(--color-border)] bg-[var(--color-surface)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]";

interface TaskDetailSheetProps {
  task: Task | null;
  orgId: string;
  projectId: string;
  onClose: () => void;
}

/** Painel lateral do quadro: resumo da tarefa sempre visível, edição sob
 * demanda, depois anexos e comentários. Não é modal — o quadro continua
 * clicável, então dá pra pular de um cartão pro outro com o painel aberto. */
export function TaskDetailSheet({ task, orgId, projectId, onClose }: TaskDetailSheetProps) {
  const qc = useQueryClient();
  const [editing, setEditing] = useState(false);
  const closeRef = useRef<HTMLButtonElement>(null);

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

  // Trocou de tarefa: sai do modo de edição e leva o foco pro painel.
  useEffect(() => {
    setEditing(false);
    if (task) closeRef.current?.focus();
  }, [task?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (!task) return;
    function onKey(e: KeyboardEvent) {
      if (e.key === "Escape") onClose();
    }
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [task, onClose]);

  const initializedKey = useRef<string | null>(null);

  useEffect(() => {
    // Depende também de members: um <select> nativo só marca uma option
    // como selecionada se ela já existir no DOM no momento do reset — sem
    // isso, o reset rodava antes da lista de membros carregar e o campo
    // sempre voltava pra "Não atribuído" visualmente. A chave inclui
    // updatedAt pra recarregar o formulário depois de salvar, mas não a
    // cada re-render (que apagaria a edição em andamento).
    const key = task ? `${task.id}:${task.updatedAt}` : null;
    if (task && members && initializedKey.current !== key) {
      initializedKey.current = key;
      reset({
        title: task.title,
        description: task.description ?? "",
        status: task.status,
        priority: task.priority,
        dueDate: task.dueDate ?? "",
        assigneeId: task.assigneeId ?? "",
      });
    }
    if (!task) initializedKey.current = null;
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
      setEditing(false);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  if (!task) return null;

  const priority = PRIORITY_DISPLAY[task.priority];
  const due = dueState(task);

  return (
    <aside
      aria-label="Detalhes da tarefa"
      className="w-[380px] shrink-0 overflow-y-auto border-l border-[var(--color-border)] bg-[var(--color-surface)] p-5"
    >
      <div className="flex items-center gap-2">
        <span className="text-sm font-semibold" style={{ color: priority.color }}>
          <span aria-hidden="true">{priority.icon}</span> {priority.label}
        </span>
        <div className="ml-auto flex gap-1.5">
          {!editing && (
            <Button size="sm" variant="ghost" onClick={() => setEditing(true)}>
              <Pencil className="size-3.5" aria-hidden="true" /> Editar
            </Button>
          )}
          <button
            ref={closeRef}
            type="button"
            onClick={onClose}
            aria-label="Fechar detalhes"
            className="flex size-8 items-center justify-center rounded-md bg-[var(--color-surface-raised)] text-[var(--color-text-muted)] hover:text-[var(--color-text)]"
          >
            <X className="size-4" aria-hidden="true" />
          </button>
        </div>
      </div>

      {editing ? (
        <form
          onSubmit={handleSubmit((d) => updateMutation.mutateAsync(d))}
          className="mt-4 space-y-4"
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

          <div className="grid grid-cols-2 gap-3">
            <div className="space-y-1.5">
              <Label htmlFor="detail-status">Situação</Label>
              <select id="detail-status" {...register("status")} className={selectClass}>
                {STATUS_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="detail-priority">Prioridade</Label>
              <select id="detail-priority" {...register("priority")} className={selectClass}>
                {PRIORITY_OPTIONS.map((o) => (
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
          </div>

          <div className="flex justify-end gap-2">
            <Button type="button" variant="ghost" onClick={() => setEditing(false)}>
              Cancelar
            </Button>
            <Button type="submit" loading={isSubmitting} disabled={!isDirty}>
              Salvar alterações
            </Button>
          </div>
        </form>
      ) : (
        <>
          <h2 className="mt-3 text-xl font-semibold leading-snug text-[var(--color-text)]">
            {task.title}
          </h2>

          <dl className="mt-4 grid grid-cols-[110px_minmax(0,1fr)] gap-x-3 gap-y-2.5 text-sm">
            <dt className="text-[var(--color-text-muted)]">Situação</dt>
            <dd className="font-semibold text-[var(--color-text)]">{STATUS_LABEL[task.status]}</dd>
            <dt className="text-[var(--color-text-muted)]">Responsável</dt>
            <dd className="font-semibold text-[var(--color-text)]">
              {task.assignee?.name ?? "Sem responsável"}
            </dd>
            <dt className="text-[var(--color-text-muted)]">Prazo</dt>
            <dd>
              {due !== "none" && task.dueDate ? (
                <span className={cn("rounded px-1.5 py-0.5 text-xs font-semibold", DUE_CHIP_CLASS[due])}>
                  {due === "done" && "✓ "}
                  {formatDueShort(task.dueDate)}
                  {due === "late" && " · atrasada"}
                </span>
              ) : (
                <span className="text-[var(--color-text-muted)]">Sem prazo</span>
              )}
            </dd>
          </dl>

          <p
            className={cn(
              "mt-4 whitespace-pre-line text-sm leading-relaxed text-[var(--color-text-muted)]",
              !task.description && "italic"
            )}
          >
            {task.description || "Sem descrição. Use Editar pra adicionar uma."}
          </p>
        </>
      )}

      <div className="mt-5 border-t border-[var(--color-border)] pt-4">
        <TaskAttachments orgId={orgId} taskId={task.id} />
      </div>

      <div className="mt-5 border-t border-[var(--color-border)] pt-4">
        <TaskComments orgId={orgId} projectId={projectId} taskId={task.id} />
      </div>
    </aside>
  );
}
