import { cn } from "@/lib/utils";

interface CardProps {
  children: React.ReactNode;
  className?: string;
  elevated?: boolean;
  interactive?: boolean;
  onClick?: () => void;
}

export function Card({ children, className, elevated, interactive, onClick }: CardProps) {
  return (
    <div
      role={onClick ? "button" : undefined}
      tabIndex={onClick ? 0 : undefined}
      onKeyDown={onClick ? (e) => e.key === "Enter" && onClick() : undefined}
      onClick={onClick}
      className={cn(
        "rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)]",
        elevated && "shadow-[var(--shadow-base)]",
        interactive && "cursor-pointer transition-all duration-150 hover:border-[var(--color-text-muted)] hover:shadow-[var(--shadow-base)]",
        className
      )}
    >
      {children}
    </div>
  );
}

export function CardHeader({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={cn("flex items-center justify-between px-5 py-4 border-b border-[var(--color-border)]", className)}>
      {children}
    </div>
  );
}

export function CardTitle({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <h3 className={cn("text-base font-semibold text-[var(--color-text)]", className)}>
      {children}
    </h3>
  );
}

export function CardContent({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={cn("p-5", className)}>
      {children}
    </div>
  );
}

export function CardFooter({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <div className={cn("flex items-center px-5 py-3 border-t border-[var(--color-border)] bg-[var(--color-surface-raised)] rounded-b-xl", className)}>
      {children}
    </div>
  );
}
