import { boardProgress } from "@/lib/task-display";
import type { Task } from "@/lib/types";

const SEGMENTS = [
  { key: "done", label: "Concluídas", color: "var(--color-progress-done)" },
  { key: "review", label: "Em revisão", color: "var(--color-progress-review)" },
  { key: "doing", label: "Em andamento", color: "var(--color-progress-doing)" },
] as const;

/** Barra empilhada do quadro: verde concluído, lilás em revisão, azul em
 * andamento, o resto (a fazer) fica no cinza do trilho. */
interface ProjectProgressProps {
  tasks: Task[];
  /** Rótulo à esquerda da contagem (a prévia da landing usa o nome do projeto). */
  label?: string;
  /** Mostra atrasadas e sem responsável ao lado da barra. */
  showStats?: boolean;
}

export function ProjectProgress({
  tasks,
  label = "Progresso do projeto",
  showStats = true,
}: ProjectProgressProps) {
  const p = boardProgress(tasks);
  const pct = (n: number) => (p.total === 0 ? 0 : (n / p.total) * 100);

  return (
    <div className="flex min-w-0 flex-1 flex-wrap items-center gap-x-5 gap-y-2">
      <div className="min-w-[240px] flex-1">
        <div className="flex justify-between text-[13px] text-[var(--color-text-muted)]">
          <span>{label}</span>
          <strong className="font-semibold text-[var(--color-text)]">
            {p.done} de {p.total} concluída{p.total === 1 ? "" : "s"}
          </strong>
        </div>
        <div
          className="mt-1.5 flex h-2 overflow-hidden rounded bg-[var(--color-surface-raised)]"
          role="img"
          aria-label={SEGMENTS.map(
            (s) => `${p[s.key]} ${s.label.toLowerCase()}`,
          ).join(", ")}
        >
          {SEGMENTS.map((s) => (
            <span
              key={s.key}
              title={`${s.label}: ${p[s.key]}`}
              style={{ width: `${pct(p[s.key])}%`, backgroundColor: s.color }}
            />
          ))}
        </div>
      </div>
      {showStats && (
        <p className="text-[13px] text-[var(--color-text-muted)]">
          {p.late > 0 ? (
            <strong className="font-semibold text-[var(--color-due-late-fg)]">
              {p.late} atrasada{p.late === 1 ? "" : "s"}
            </strong>
          ) : (
            "Nada atrasado"
          )}
          {" · "}
          {p.unassigned === 0
            ? "todas com responsável"
            : `${p.unassigned} sem responsável`}
        </p>
      )}
    </div>
  );
}
