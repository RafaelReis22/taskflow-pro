"use client";

import { useCallback, useState } from "react";
import {
  DndContext,
  DragEndEvent,
  DragOverlay,
  DragStartEvent,
  PointerSensor,
  useSensor,
  useSensors,
  closestCorners,
} from "@dnd-kit/core";
import {
  SortableContext,
  verticalListSortingStrategy,
} from "@dnd-kit/sortable";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, History } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Spinner } from "@/components/ui/spinner";
import { TaskCard } from "./TaskCard";
import { TaskColumn } from "./TaskColumn";
import { CreateTaskDialog } from "./CreateTaskDialog";
import { TaskDetailSheet } from "./TaskDetailSheet";
import { ProjectProgress } from "./ProjectProgress";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { getErrorMessage } from "@/lib/utils";
import { STATUS_OPTIONS } from "@/lib/task-display";
import { useActivityPanel } from "@/components/project/ActivityPanelContext";
import type { Task, TaskStatus } from "@/lib/types";

const COLUMNS = STATUS_OPTIONS;

interface KanbanBoardClientProps {
  projectId: string;
}

export function KanbanBoardClient({ projectId }: KanbanBoardClientProps) {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const qc = useQueryClient();
  const [activeTask, setActiveTask] = useState<Task | null>(null);
  const [createStatus, setCreateStatus] = useState<TaskStatus | null>(null);
  // Guarda só o id: a tarefa exibida vem sempre da lista atual, então o
  // painel reflete na hora o que foi salvo ou arrastado.
  const [detailTaskId, setDetailTaskId] = useState<string | null>(null);
  const { open: activityOpen, toggle: toggleActivity } = useActivityPanel();

  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 5 } }),
  );

  const { data: tasks = [], isLoading } = useQuery({
    queryKey: ["tasks", orgId, projectId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Task[] }>(
        `/organizations/${orgId}/projects/${projectId}/tasks`,
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const moveMutation = useMutation({
    mutationFn: async ({
      taskId,
      status,
    }: {
      taskId: string;
      status: TaskStatus;
    }) => {
      // O backend só expõe PUT para atualizar tarefa (aceita campos
      // parciais — só os não-nulos são aplicados), não existe PATCH.
      await apiClient.put(
        `/organizations/${orgId}/projects/${projectId}/tasks/${taskId}`,
        { status },
      );
    },
    onSuccess: () => {
      // O card já foi movido otimisticamente no cache local (setQueryData
      // em handleDragEnd) — mas isso não avisa a query separada
      // ["tasks", "my", orgId] que a tela de Início usa, então mudar o
      // status de uma tarefa por aqui nunca refletia lá sem dar reload.
      qc.invalidateQueries({ queryKey: ["tasks", "my", orgId] });
    },
    onError: (err) => {
      toast.error(getErrorMessage(err));
      qc.invalidateQueries({ queryKey: ["tasks", orgId, projectId] });
    },
  });

  function tasksByStatus(status: TaskStatus) {
    return tasks.filter((t) => t.status === status);
  }

  function handleDragStart({ active }: DragStartEvent) {
    const task = tasks.find((t) => t.id === active.id);
    setActiveTask(task ?? null);
  }

  function handleDragEnd({ active, over }: DragEndEvent) {
    setActiveTask(null);
    if (!over) return;

    const task = tasks.find((t) => t.id === active.id);
    if (!task) return;

    // `over.id` pode ser um ID de coluna ou de outra tarefa
    const targetStatus = COLUMNS.find((c) => c.value === over.id)?.value;
    const targetTask = tasks.find((t) => t.id === over.id);
    const newStatus = targetStatus ?? targetTask?.status;

    if (newStatus && newStatus !== task.status) {
      // Atualiza otimisticamente no cache
      qc.setQueryData<Task[]>(["tasks", orgId, projectId], (prev) =>
        (prev ?? []).map((t) =>
          t.id === task.id ? { ...t, status: newStatus } : t,
        ),
      );
      moveMutation.mutate({ taskId: task.id, status: newStatus });
    }
  }

  const detailTask = tasks.find((t) => t.id === detailTaskId) ?? null;
  const closeDetail = useCallback(() => setDetailTaskId(null), []);

  if (isLoading) {
    return (
      <div className="flex h-full items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col">
      <div className="mx-6 mt-4 flex flex-wrap items-center gap-4 rounded-md border border-[var(--color-border)] bg-[var(--color-surface)] px-4 py-3">
        <ProjectProgress tasks={tasks} />
        <div className="flex items-center gap-2">
          <Button
            size="sm"
            variant={activityOpen ? "secondary" : "outline"}
            onClick={toggleActivity}
          >
            <History className="size-4" /> Atividade recente
          </Button>
          <Button size="sm" onClick={() => setCreateStatus("TODO")}>
            <Plus className="size-4" /> Nova tarefa
          </Button>
        </div>
      </div>

      <div className="flex min-h-0 flex-1">
        <div className="min-w-0 flex-1 overflow-x-auto">
          <DndContext
            sensors={sensors}
            collisionDetection={closestCorners}
            onDragStart={handleDragStart}
            onDragEnd={handleDragEnd}
          >
            <div className="flex min-w-max items-start gap-3 p-6">
              {COLUMNS.map((col) => {
                const colTasks = tasksByStatus(col.value);
                return (
                  <TaskColumn
                    key={col.value}
                    id={col.value}
                    label={col.label}
                    count={colTasks.length}
                    onAddTask={() => setCreateStatus(col.value)}
                  >
                    <SortableContext
                      items={colTasks.map((t) => t.id)}
                      strategy={verticalListSortingStrategy}
                    >
                      {colTasks.map((task) => (
                        <TaskCard
                          key={task.id}
                          task={task}
                          orgId={orgId!}
                          projectId={projectId}
                          selected={task.id === detailTaskId}
                          onOpenDetail={(t) => setDetailTaskId(t.id)}
                        />
                      ))}
                    </SortableContext>
                  </TaskColumn>
                );
              })}
            </div>

            <DragOverlay>
              {activeTask && (
                <TaskCard
                  task={activeTask}
                  orgId={orgId!}
                  projectId={projectId}
                  overlay
                />
              )}
            </DragOverlay>
          </DndContext>
        </div>

        <TaskDetailSheet
          task={detailTask}
          orgId={orgId!}
          projectId={projectId}
          onClose={closeDetail}
        />
      </div>

      {createStatus && (
        <CreateTaskDialog
          open
          orgId={orgId!}
          projectId={projectId}
          defaultStatus={createStatus}
          onClose={() => setCreateStatus(null)}
        />
      )}
    </div>
  );
}
