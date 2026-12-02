import { cn } from "@/lib/utils";
import { Avatar } from "@/components/ui/avatar";
import { DUE_CHIP_CLASS, PRIORITY_DISPLAY, dueState, formatDueShort } from "@/lib/task-display";
import type { Task } from "@/lib/types";

/** Superfície do cartão (borda, fundo, sombra) — igual no quadro e nas
 * prévias da landing e do login. */
export const TASK_CARD_SURFACE =
  "rounded-md border bg-[var(--color-surface)] px-3.5 py-3 shadow-card";

const dueChipLabel = { late: "Atrasada, prazo", done: "Concluída, prazo", upcoming: "Prazo" } as const;

type CardTask = Pick<Task, "title" | "priority" | "status" | "dueDate" | "assignee">;

/** Conteúdo do cartão: título, prioridade em texto colorido, chip de prazo
 * e avatar. Sem hooks, então também renderiza no servidor (landing). */
export function TaskCardBody({ task }: { task: CardTask }) {
  const priority = PRIORITY_DISPLAY[task.priority];
  const due = dueState(task);
  const isDone = task.status === "DONE";

  return (
    <>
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
            className={cn("rounded px-1.5 py-0.5 text-xs font-semibold tabular-nums", DUE_CHIP_CLASS[due])}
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
    </>
  );
}
