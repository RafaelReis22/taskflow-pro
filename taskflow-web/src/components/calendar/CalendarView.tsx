"use client";

import { useMemo, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import {
  addMonths,
  eachDayOfInterval,
  endOfMonth,
  endOfWeek,
  format,
  isSameMonth,
  isToday,
  startOfMonth,
  startOfWeek,
  subMonths,
} from "date-fns";
import { ptBR } from "date-fns/locale";
import { ChevronLeft, ChevronRight, CalendarDays, X } from "lucide-react";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { cn } from "@/lib/utils";
import type { CalendarTask, TaskPriority } from "@/lib/types";

const WEEKDAY_LABELS = ["Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb"];

function capitalizeFirst(text: string): string {
  return text.charAt(0).toUpperCase() + text.slice(1);
}

const PRIORITY_DOT: Record<TaskPriority, string> = {
  LOW: "bg-slate-400",
  MEDIUM: "bg-blue-500",
  HIGH: "bg-amber-500",
  URGENT: "bg-red-500",
};

const MAX_VISIBLE_PER_DAY = 3;

export function CalendarView() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const [monthCursor, setMonthCursor] = useState(() => new Date());
  const [selectedDay, setSelectedDay] = useState<Date | null>(null);

  const monthStart = startOfMonth(monthCursor);
  const monthEnd = endOfMonth(monthCursor);
  const gridStart = startOfWeek(monthStart);
  const gridEnd = endOfWeek(monthEnd);

  const rangeStart = format(gridStart, "yyyy-MM-dd");
  const rangeEnd = format(gridEnd, "yyyy-MM-dd");

  const { data: tasks, isLoading } = useQuery({
    queryKey: ["calendar-tasks", orgId, rangeStart, rangeEnd],
    queryFn: async () => {
      const res = await apiClient.get<{ data: CalendarTask[] }>(
        `/organizations/${orgId}/calendar/tasks`,
        { params: { start: rangeStart, end: rangeEnd } }
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const tasksByDay = useMemo(() => {
    const map = new Map<string, CalendarTask[]>();
    for (const task of tasks ?? []) {
      const key = task.dueDate;
      const existing = map.get(key) ?? [];
      map.set(key, [...existing, task]);
    }
    return map;
  }, [tasks]);

  const days = eachDayOfInterval({ start: gridStart, end: gridEnd });
  const selectedDayTasks = selectedDay
    ? (tasksByDay.get(format(selectedDay, "yyyy-MM-dd")) ?? [])
    : [];

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-semibold text-[var(--color-text)]">
          {capitalizeFirst(format(monthCursor, "MMMM yyyy", { locale: ptBR }))}
        </h2>
        <div className="flex items-center gap-1">
          <button
            onClick={() => setMonthCursor((d) => subMonths(d, 1))}
            className="p-1.5 rounded-lg text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)] transition-colors"
            aria-label="Mês anterior"
          >
            <ChevronLeft className="size-4" />
          </button>
          <button
            onClick={() => setMonthCursor(new Date())}
            className="px-3 py-1.5 rounded-lg text-xs font-medium text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)] transition-colors"
          >
            Hoje
          </button>
          <button
            onClick={() => setMonthCursor((d) => addMonths(d, 1))}
            className="p-1.5 rounded-lg text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)] transition-colors"
            aria-label="Próximo mês"
          >
            <ChevronRight className="size-4" />
          </button>
        </div>
      </div>

      <div className="rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] overflow-hidden">
        <div className="grid grid-cols-7 border-b border-[var(--color-border)]">
          {WEEKDAY_LABELS.map((label) => (
            <div
              key={label}
              className="px-2 py-2 text-center text-xs font-medium text-[var(--color-text-muted)]"
            >
              {label}
            </div>
          ))}
        </div>

        <div className="grid grid-cols-7">
          {days.map((day) => {
            const key = format(day, "yyyy-MM-dd");
            const dayTasks = tasksByDay.get(key) ?? [];
            const visibleTasks = dayTasks.slice(0, MAX_VISIBLE_PER_DAY);
            const overflowCount = dayTasks.length - visibleTasks.length;
            const inCurrentMonth = isSameMonth(day, monthCursor);

            return (
              <button
                key={key}
                onClick={() => dayTasks.length > 0 && setSelectedDay(day)}
                className={cn(
                  "min-h-[92px] border-b border-r border-[var(--color-border)] p-1.5 text-left align-top",
                  "flex flex-col gap-1 transition-colors",
                  !inCurrentMonth && "bg-[var(--color-surface-raised)]/40",
                  dayTasks.length > 0 && "hover:bg-[var(--color-surface-raised)] cursor-pointer"
                )}
              >
                <span
                  className={cn(
                    "text-xs font-medium size-5 flex items-center justify-center rounded-full shrink-0",
                    !inCurrentMonth && "text-[var(--color-text-muted)]/50",
                    inCurrentMonth && "text-[var(--color-text)]",
                    isToday(day) && "bg-[var(--color-accent)] text-white"
                  )}
                >
                  {format(day, "d")}
                </span>

                <div className="space-y-0.5 min-w-0">
                  {visibleTasks.map((task) => (
                    <div
                      key={task.id}
                      className="flex items-center gap-1 rounded px-1 py-0.5 bg-[var(--color-surface-raised)] text-[10px] leading-tight"
                      title={`${task.title} — ${task.projectName}`}
                    >
                      <span
                        className={cn("size-1.5 rounded-full shrink-0", PRIORITY_DOT[task.priority])}
                        aria-hidden="true"
                      />
                      <span className="truncate text-[var(--color-text)]">{task.title}</span>
                    </div>
                  ))}
                  {overflowCount > 0 && (
                    <span className="text-[10px] text-[var(--color-text-muted)] pl-1">
                      +{overflowCount} mais
                    </span>
                  )}
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {isLoading && (
        <p className="text-sm text-[var(--color-text-muted)]">Carregando tarefas...</p>
      )}

      {!isLoading && (tasks?.length ?? 0) === 0 && (
        <div className="flex flex-col items-center justify-center gap-2 py-10 text-[var(--color-text-muted)]">
          <CalendarDays className="size-8 opacity-50" />
          <p className="text-sm">Nenhuma tarefa com prazo neste mês.</p>
        </div>
      )}

      {selectedDay && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
          onClick={() => setSelectedDay(null)}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] p-5 shadow-[var(--shadow-lg)]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-sm font-semibold text-[var(--color-text)]">
                {capitalizeFirst(format(selectedDay, "EEEE, d 'de' MMMM", { locale: ptBR }))}
              </h3>
              <button
                onClick={() => setSelectedDay(null)}
                className="p-1 rounded-md text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)]"
                aria-label="Fechar"
              >
                <X className="size-4" />
              </button>
            </div>
            <ul className="space-y-2 max-h-80 overflow-y-auto">
              {selectedDayTasks.map((task) => (
                <li
                  key={task.id}
                  className="flex items-start gap-2 rounded-lg border border-[var(--color-border)] p-2.5"
                >
                  <span
                    className={cn("size-2 rounded-full mt-1 shrink-0", PRIORITY_DOT[task.priority])}
                    aria-hidden="true"
                  />
                  <div className="min-w-0">
                    <p className="text-sm font-medium text-[var(--color-text)] truncate">
                      {task.title}
                    </p>
                    <p className="text-xs text-[var(--color-text-muted)] truncate">
                      {task.projectName}
                      {task.assigneeName ? ` · ${task.assigneeName}` : ""}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
    </div>
  );
}
