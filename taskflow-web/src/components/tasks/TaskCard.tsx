"use client";

import { useSortable } from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";
import { GripVertical } from "lucide-react";
import { cn } from "@/lib/utils";
import { Avatar } from "@/components/ui/avatar";
import { PRIORITY_DISPLAY, dueState, formatDueShort } from "@/lib/task-display";
import type { Task } from "@/lib/types";

interface TaskCardProps {
  task: Task;
  orgId: string;
  projectId: string;
  overlay?: boolean;
  selected?: boolean;
  onOpenDetail?: (task: Task) => void;
}

const dueChipClass = {
  late: "bg-[var(--color-due-late-bg)] text-[var(--color-due-late-fg)]",
  done: "bg-[var(--color-due-done-bg)] text-[var(--color-due-done-fg)]",
  upcoming: "bg-[var(--color-surface-raised)] text-[var(--color-text-muted)]",
} as const;

const dueChipLabel = { late: "Atrasada, prazo", done: "Concluída, prazo", upcoming: "Prazo" } as const;

export function TaskCard({ task, overlay, selected, onOpenDetail }: TaskCardProps) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: task.id,
  });

  const priority = PRIORITY_DISPLAY[task.priority];
  const due = dueState(task);
  const isDone = task.status === "DONE";
  const canOpen = !overlay && !!onOpenDetail;

  function open() {
    if (!isDragging && canOpen) onOpenDetail?.(task);
  }

  return (
    <article
      ref={setNodeRef}
      style={{ transform: CSS.Transform.toString(transform), transition }}
      onClick={open}
      onKeyDown={(e) => {
        if (e.target === e.currentTarget && (e.key === "Enter" || e.key === " ")) {
          e.preventDefault();
          open();
        }
      }}
      tabIndex={canOpen ? 0 : undefined}
      aria-label={task.title}
      className={cn(
        "group relative rounded-md border bg-[var(--color-surface)] px-3.5 py-3 shadow-card",
        "transition-[border-color,box-shadow] duration-100",
        selected
          ? "border-[var(--color-accent)] ring-1 ring-[var(--color-accent)]"
          : "border-[var(--color-border)] hover:border-[var(--color-text-muted)]",
        canOpen ? "cursor-pointer" : "cursor-default",
        isDragging && "opacity-40",
        overlay && "rotate-2 shadow-lg cursor-grabbing"
      )}
    >
      <button
        type="button"
        className={cn(
          "absolute right-1.5 top-1.5 rounded p-1 opacity-0 group-hover:opacity-100 focus-visible:opacity-100",
          "text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] cursor-grab active:cursor-grabbing"
        )}
        aria-label="Arrastar tarefa"
        onClick={(e) => e.stopPropagation()}
        {...attributes}
        {...listeners}
      >
        <GripVertical className="size-3.5" aria-hidden="true" />
      </button>

      <p
        className={cn(
          "pr-5 text-[15px] leading-snug line-clamp-3",
          isDone ? "text-[var(--color-text-muted)] line-through" : "text-[var(--color-text)]"
        )}
      >
        {task.title}
      </p>

      <div className="mt-3 flex items-center gap-2.5">
        <span className="text-[13px] font-semibold" style={{ color: priority.color }}>
          <span aria-hidden="true">{priority.icon}</span> {priority.label}
        </span>

        {due !== "none" && task.dueDate && (
          <span
            className={cn("rounded px-1.5 py-0.5 text-xs font-semibold tabular-nums", dueChipClass[due])}
            aria-label={`${dueChipLabel[due]} ${formatDueShort(task.dueDate)}`}
          >
            {due === "done" && <span aria-hidden="true">✓ </span>}
            {formatDueShort(task.dueDate)}
          </span>
        )}

        <span className="ml-auto">
          {task.assignee ? (
            <span title={task.assignee.name} aria-label={`Responsável: ${task.assignee.name}`} role="img">
              <Avatar src={task.assignee.avatarUrl} name={task.assignee.name} size="sm" />
            </span>
          ) : (
            <span
              role="img"
              aria-label="Sem responsável"
              title="Sem responsável"
              className="block size-8 rounded-full border border-dashed border-[var(--color-text-muted)]"
            />
          )}
        </span>
      </div>
    </article>
  );
}
