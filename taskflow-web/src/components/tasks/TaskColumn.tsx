"use client";

import { useDroppable } from "@dnd-kit/core";
import { Plus } from "lucide-react";
import { cn } from "@/lib/utils";
import type { TaskStatus } from "@/lib/types";

const columnColors: Record<TaskStatus, string> = {
  TODO: "bg-slate-400",
  IN_PROGRESS: "bg-blue-500",
  IN_REVIEW: "bg-amber-500",
  DONE: "bg-emerald-500",
};

const columnBorderColors: Record<TaskStatus, string> = {
  TODO: "oklch(70% 0 0)",
  IN_PROGRESS: "oklch(62% 0.19 255)",
  IN_REVIEW: "oklch(75% 0.16 75)",
  DONE: "oklch(72% 0.17 155)",
};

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
    <div className="flex flex-col w-72 shrink-0">
      {/* Cabeçalho da coluna */}
      <div className="flex items-center gap-2 mb-3">
        <span
          className={cn("size-2 rounded-full", columnColors[id])}
          aria-hidden="true"
        />
        <h2 className="text-sm font-semibold text-[var(--color-text)]">
          {label}
        </h2>
        <span className="ml-auto text-xs font-medium text-[var(--color-text-muted)] tabular-nums bg-[var(--color-surface-raised)] px-2 py-0.5 rounded-full">
          {count}
        </span>
      </div>

      {/* Área droppable — acento de cor no topo por status, em vez de
          todas as 4 colunas serem visualmente idênticas exceto pela
          bolinha no cabeçalho. */}
      <div
        ref={setNodeRef}
        className={cn(
          "flex-1 flex flex-col gap-2 rounded-xl p-2 pt-3 min-h-[400px] transition-colors duration-150 relative overflow-hidden",
          "bg-[var(--color-surface-raised)] border border-[var(--color-border)]",
          isOver && "border-[var(--color-accent)] bg-[var(--color-accent)]/5"
        )}
      >
        <div
          className="absolute inset-x-0 top-0 h-1"
          style={{ background: columnBorderColors[id] }}
          aria-hidden="true"
        />
        {children}

        <button
          onClick={onAddTask}
          className={cn(
            "flex items-center gap-2 w-full px-3 py-2 rounded-lg text-sm mt-1",
            "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface)] transition-colors"
          )}
          aria-label={`Adicionar tarefa em ${label}`}
        >
          <Plus className="size-3.5" aria-hidden="true" />
          Adicionar
        </button>
      </div>
    </div>
  );
}
