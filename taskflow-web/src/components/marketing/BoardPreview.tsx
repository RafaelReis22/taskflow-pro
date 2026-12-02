import { cn } from "@/lib/utils";
import { STATUS_LABEL } from "@/lib/task-display";
import { ProjectProgress } from "@/components/tasks/ProjectProgress";
import { TaskCardBody, TASK_CARD_SURFACE } from "@/components/tasks/TaskCardBody";
import type { TaskStatus } from "@/lib/types";
import { sampleTasks } from "./sampleBoard";

const COLUMNS: TaskStatus[] = ["TODO", "IN_PROGRESS", "DONE"];
const PER_COLUMN = 2;

/** Prévia estática do quadro para a landing: mesmos cartões, colunas e
 * barra de progresso do app, com dados de exemplo. */
export function BoardPreview({ className }: { className?: string }) {
  const tasks = sampleTasks();

  return (
    <figure
      className={cn(
        "rounded-2xl border border-[var(--color-border)] bg-[var(--color-background)] p-4 shadow-2xl shadow-slate-900/20",
        className
      )}
    >
      <figcaption className="sr-only">Exemplo de quadro do TaskFlow Pro</figcaption>
      <div className="mb-3 rounded-md border border-[var(--color-border)] bg-[var(--color-surface)] px-4 py-3">
        <ProjectProgress tasks={tasks} label="Lançamento do app v2" showStats={false} />
      </div>
      <div className="grid gap-3 md:grid-cols-3" aria-hidden="true">
        {COLUMNS.map((status) => {
          const column = tasks.filter((t) => t.status === status);
          return (
            <div key={status} className="rounded-xl bg-[var(--color-surface-raised)] p-2">
              <div className="flex items-center justify-between px-2 pb-2 pt-1 text-sm font-bold text-[var(--color-text)]">
                {STATUS_LABEL[status]}
                <span className="text-xs text-[var(--color-text-muted)]">{column.length}</span>
              </div>
              <div className="flex flex-col gap-2">
                {column.slice(0, PER_COLUMN).map((task) => (
                  <div
                    key={task.id}
                    className={cn(
                      TASK_CARD_SURFACE,
                      task.priority === "URGENT"
                        ? "border-[var(--color-accent)] ring-1 ring-[var(--color-accent)]"
                        : "border-[var(--color-border)]"
                    )}
                  >
                    <TaskCardBody task={task} />
                  </div>
                ))}
              </div>
            </div>
          );
        })}
      </div>
    </figure>
  );
}
