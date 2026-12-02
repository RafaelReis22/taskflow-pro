import { format, isBefore, parseISO, startOfDay } from "date-fns";
import { ptBR } from "date-fns/locale";
import type { Task, TaskPriority, TaskStatus } from "@/lib/types";

/** Rótulo, seta e cor de cada prioridade — o cartão mostra só texto
 * colorido, sem etiqueta em bloco. */
export const PRIORITY_DISPLAY: Record<TaskPriority, { label: string; icon: string; color: string }> = {
  URGENT: { label: "Urgente", icon: "⇈", color: "var(--color-priority-urgent)" },
  HIGH: { label: "Alta", icon: "↑", color: "var(--color-priority-high)" },
  MEDIUM: { label: "Média", icon: "=", color: "var(--color-priority-medium)" },
  LOW: { label: "Baixa", icon: "↓", color: "var(--color-priority-low)" },
};

export const STATUS_LABEL: Record<TaskStatus, string> = {
  TODO: "A fazer",
  IN_PROGRESS: "Em andamento",
  IN_REVIEW: "Em revisão",
  DONE: "Concluído",
};

/** Na ordem das colunas do quadro e dos selects de formulário. */
export const STATUS_OPTIONS = (["TODO", "IN_PROGRESS", "IN_REVIEW", "DONE"] as const).map((value) => ({
  value,
  label: STATUS_LABEL[value],
}));

export const PRIORITY_OPTIONS = (["LOW", "MEDIUM", "HIGH", "URGENT"] as const).map((value) => ({
  value,
  label: PRIORITY_DISPLAY[value].label,
}));

export type DueState = "none" | "late" | "done" | "upcoming";

/** Situação do prazo: concluída vence qualquer data; atrasada é prazo
 * anterior a hoje (o próprio dia ainda não conta como atraso). */
export function dueState(task: Pick<Task, "dueDate" | "status">, today: Date = new Date()): DueState {
  if (!task.dueDate) return "none";
  if (task.status === "DONE") return "done";
  return isBefore(parseISO(task.dueDate), startOfDay(today)) ? "late" : "upcoming";
}

/** Cores do chip de prazo (cartão e painel de detalhe). */
export const DUE_CHIP_CLASS: Record<Exclude<DueState, "none">, string> = {
  late: "bg-[var(--color-due-late-bg)] text-[var(--color-due-late-fg)]",
  done: "bg-[var(--color-due-done-bg)] text-[var(--color-due-done-fg)]",
  upcoming: "bg-[var(--color-surface-raised)] text-[var(--color-text-muted)]",
};

/** Prazo curto para o cartão: "3 dez". */
export function formatDueShort(dueDate: string): string {
  return format(parseISO(dueDate), "d MMM", { locale: ptBR }).replace(".", "");
}

export interface BoardProgress {
  total: number;
  done: number;
  review: number;
  doing: number;
  late: number;
  unassigned: number;
}

export function boardProgress(tasks: Task[], today: Date = new Date()): BoardProgress {
  return tasks.reduce<BoardProgress>(
    (acc, t) => ({
      total: acc.total + 1,
      done: acc.done + (t.status === "DONE" ? 1 : 0),
      review: acc.review + (t.status === "IN_REVIEW" ? 1 : 0),
      doing: acc.doing + (t.status === "IN_PROGRESS" ? 1 : 0),
      late: acc.late + (dueState(t, today) === "late" ? 1 : 0),
      unassigned: acc.unassigned + (t.status !== "DONE" && !t.assigneeId ? 1 : 0),
    }),
    { total: 0, done: 0, review: 0, doing: 0, late: 0, unassigned: 0 }
  );
}
