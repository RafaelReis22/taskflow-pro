import { cn } from "@/lib/utils";
import type { TaskStatus, TaskPriority, ProjectStatus } from "@/lib/types";

type BadgeVariant =
  | "default"
  | "success"
  | "warning"
  | "error"
  | "info"
  | "muted";

interface BadgeProps {
  children: React.ReactNode;
  variant?: BadgeVariant;
  className?: string;
  dot?: boolean;
}

const variantStyles: Record<BadgeVariant, string> = {
  default: "bg-[var(--color-surface-raised)] text-[var(--color-text)] border border-[var(--color-border)]",
  success: "bg-emerald-50 text-emerald-700 border border-emerald-200 dark:bg-emerald-950 dark:text-emerald-400 dark:border-emerald-800",
  warning: "bg-amber-50 text-amber-700 border border-amber-200 dark:bg-amber-950 dark:text-amber-400 dark:border-amber-800",
  error: "bg-red-50 text-red-700 border border-red-200 dark:bg-red-950 dark:text-red-400 dark:border-red-800",
  info: "bg-blue-50 text-blue-700 border border-blue-200 dark:bg-blue-950 dark:text-blue-400 dark:border-blue-800",
  muted: "bg-transparent text-[var(--color-text-muted)] border border-[var(--color-border)]",
};

export function Badge({ children, variant = "default", className, dot }: BadgeProps) {
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium leading-none",
        variantStyles[variant],
        className
      )}
    >
      {dot && (
        <span className="size-1.5 rounded-full bg-current" aria-hidden="true" />
      )}
      {children}
    </span>
  );
}

// Helpers para badges de domínio

export function TaskStatusBadge({ status }: { status: TaskStatus }) {
  const map: Record<TaskStatus, { label: string; variant: BadgeVariant }> = {
    TODO: { label: "A fazer", variant: "muted" },
    IN_PROGRESS: { label: "Em progresso", variant: "info" },
    IN_REVIEW: { label: "Em revisão", variant: "warning" },
    DONE: { label: "Concluído", variant: "success" },
  };
  const { label, variant } = map[status];
  return <Badge variant={variant}>{label}</Badge>;
}

export function TaskPriorityBadge({ priority }: { priority: TaskPriority }) {
  const map: Record<TaskPriority, { label: string; variant: BadgeVariant }> = {
    LOW: { label: "Baixa", variant: "muted" },
    MEDIUM: { label: "Média", variant: "info" },
    HIGH: { label: "Alta", variant: "warning" },
    URGENT: { label: "Urgente", variant: "error" },
  };
  const { label, variant } = map[priority];
  return (
    <Badge variant={variant} dot>
      {label}
    </Badge>
  );
}

export function ProjectStatusBadge({ status }: { status: ProjectStatus }) {
  const map: Record<ProjectStatus, { label: string; variant: BadgeVariant }> = {
    ACTIVE: { label: "Ativo", variant: "success" },
    ARCHIVED: { label: "Arquivado", variant: "muted" },
    COMPLETED: { label: "Concluído", variant: "info" },
  };
  const { label, variant } = map[status];
  return <Badge variant={variant}>{label}</Badge>;
}
