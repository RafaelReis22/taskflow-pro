import { cn } from "@/lib/utils";

/** Marca: duas colunas de quadro dentro de um quadrado roxo. `inverted`
 * é para fundos roxos (nav da landing): quadrado branco, colunas roxas. */
export function Logo({ inverted = false, className }: { inverted?: boolean; className?: string }) {
  return (
    <span className={cn("flex items-center gap-2.5", className)}>
      <span
        className={cn(
          "flex size-7 shrink-0 gap-[3px] rounded-md p-[5px]",
          inverted ? "bg-white" : "bg-[var(--color-accent)]"
        )}
        aria-hidden="true"
      >
        <span className={cn("flex-1 rounded-sm", inverted ? "bg-[var(--color-band)]" : "bg-white")} />
        <span className={cn("h-3/5 flex-1 rounded-sm", inverted ? "bg-[var(--color-band)]" : "bg-white")} />
      </span>
      <span
        className={cn(
          "truncate text-base font-bold tracking-tight",
          inverted ? "text-white" : "text-[var(--color-accent)]"
        )}
      >
        TaskFlow Pro
      </span>
    </span>
  );
}
