"use client";

import { useDroppable } from "@dnd-kit/core";
import { Plus } from "lucide-react";
import { cn } from "@/lib/utils";
import type { TaskStatus } from "@/lib/types";

interface TaskColumnProps {
  id: TaskStatus;
  label: string;
  count: number;
  children: React.ReactNode;
  onAddTask: () => void;
}

export function TaskColumn({ id, label, count, children, onAddTask }: TaskColumnProps) {
  const { setNodeRef, isOver } = useDroppable({ id });

  return (
    <section
      className="flex w-[272px] shrink-0 flex-col rounded-xl bg-[var(--color-surface-raised)] p-2"
      aria-label={label}
    >
      <div className="flex items-center justify-between px-2 pb-2.5 pt-1">
        <h2 className="text-sm font-bold text-[var(--color-text)]">{label}</h2>
        <span className="text-xs font-bold tabular-nums text-[var(--color-text-muted)]">{count}</span>
      </div>

      {/* Área droppable */}
      <div
        ref={setNodeRef}
        className={cn(
          "flex min-h-[120px] flex-col gap-2 rounded-lg transition-colors duration-150",
          isOver && "bg-[var(--color-accent-soft)] outline outline-2 outline-[var(--color-accent)]"
        )}
      >
        {children}
      </div>

      <button
        type="button"
        onClick={onAddTask}
        className={cn(
          "mt-1.5 flex w-full items-center gap-2 rounded-lg px-2 py-2 text-sm font-semibold",
          "text-[var(--color-text-muted)] hover:bg-[var(--color-border)] hover:text-[var(--color-text)] transition-colors"
        )}
        aria-label={`Adicionar tarefa em ${label}`}
      >
        <Plus className="size-4" aria-hidden="true" />
        Adicionar um cartão
      </button>
    </section>
  );
}
