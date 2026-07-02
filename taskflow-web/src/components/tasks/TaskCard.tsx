"use client";

import { useSortable } from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";
import { Calendar, GripVertical } from "lucide-react";
import { cn, formatDate } from "@/lib/utils";
import { Avatar } from "@/components/ui/avatar";
import { TaskPriorityBadge } from "@/components/ui/badge";
import type { Task } from "@/lib/types";

interface TaskCardProps {
  task: Task;
  orgId: string;
  projectId: string;
  overlay?: boolean;
  onOpenDetail?: (task: Task) => void;
}

export function TaskCard({ task, overlay, onOpenDetail }: TaskCardProps) {
  const {
    attributes,
    listeners,
    setNodeRef,
    transform,
    transition,
    isDragging,
  } = useSortable({ id: task.id });

  const style = {
    transform: CSS.Transform.toString(transform),
    transition,
  };

  const priorityAccent: Record<typeof task.priority, string> = {
    LOW: "transparent",
    MEDIUM: "oklch(65% 0.17 255)",
    HIGH: "oklch(75% 0.16 75)",
    URGENT: "oklch(62% 0.21 25)",
  };

  return (
    <article
      ref={setNodeRef}
      style={style}
      onClick={() => !isDragging && !overlay && onOpenDetail?.(task)}
      className={cn(
        "group relative overflow-hidden rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] p-3.5",
        "shadow-[var(--shadow-sm)] hover:shadow-[var(--shadow-base)] hover:border-[var(--color-text-muted)] hover:-translate-y-0.5",
        "transition-all duration-150",
        !overlay && onOpenDetail && "cursor-pointer",
        !overlay && !onOpenDetail && "cursor-default",
        isDragging && "opacity-40 ring-2 ring-[var(--color-accent)]",
        overlay && "rotate-2 opacity-95 shadow-[var(--shadow-lg)] cursor-grabbing"
      )}
      aria-label={task.title}
    >
      {/* Faixa de prioridade — só chama atenção quando não é baixa/padrão,
          scan visual rápido sem precisar ler o badge de texto. */}
      <div
        className="absolute inset-y-0 left-0 w-1"
        style={{ background: priorityAccent[task.priority] }}
        aria-hidden="true"
      />
      {/* Drag handle */}
      <button
        className={cn(
          "absolute left-1 top-1/2 -translate-y-1/2 p-1 rounded opacity-0 group-hover:opacity-100",
          "text-[var(--color-text-muted)] hover:text-[var(--color-text)] cursor-grab active:cursor-grabbing",
          "transition-opacity duration-100 focus-visible:opacity-100"
        )}
        aria-label="Arrastar tarefa"
        {...attributes}
        {...listeners}
      >
        <GripVertical className="size-3.5" aria-hidden="true" />
      </button>

      <div className="pl-4 space-y-2">
        <p className="text-sm font-medium text-[var(--color-text)] leading-snug line-clamp-2">
          {task.title}
        </p>

        {task.description && (
          <p className="text-xs text-[var(--color-text-muted)] line-clamp-2">
            {task.description}
          </p>
        )}

        <div className="flex items-center gap-2 flex-wrap">
          <TaskPriorityBadge priority={task.priority} />
          {task.dueDate && (
            <span className="flex items-center gap-1 text-xs text-[var(--color-text-muted)]">
              <Calendar className="size-3" aria-hidden="true" />
              {formatDate(task.dueDate)}
            </span>
          )}
        </div>

        {task.assignee && (
          <div className="flex items-center gap-1.5">
            <Avatar
              src={task.assignee.avatarUrl}
              name={task.assignee.name}
              size="xs"
            />
            <span className="text-xs text-[var(--color-text-muted)]">
              {task.assignee.name}
            </span>
          </div>
        )}
      </div>
    </article>
  );
}
