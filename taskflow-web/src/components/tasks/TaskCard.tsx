"use client";

import { useSortable } from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";
import { GripVertical } from "lucide-react";
import { cn } from "@/lib/utils";
import { TaskCardBody, TASK_CARD_SURFACE } from "./TaskCardBody";
import type { Task } from "@/lib/types";

interface TaskCardProps {
  task: Task;
  orgId: string;
  projectId: string;
  overlay?: boolean;
  selected?: boolean;
  onOpenDetail?: (task: Task) => void;
}


export function TaskCard({ task, overlay, selected, onOpenDetail }: TaskCardProps) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({
    id: task.id,
  });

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
        "group relative",
        TASK_CARD_SURFACE,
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

      <TaskCardBody task={task} />
    </article>
  );
}
