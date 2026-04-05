import { type ButtonHTMLAttributes, forwardRef } from "react";
import { cn } from "@/lib/utils";
import { Spinner } from "./spinner";

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: "primary" | "secondary" | "ghost" | "destructive" | "outline";
  size?: "xs" | "sm" | "md" | "lg";
  loading?: boolean;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  (
    {
      variant = "primary",
      size = "md",
      loading = false,
      className,
      children,
      disabled,
      ...props
    },
    ref
  ) => {
    const sizes = {
      xs: "h-7 px-2.5 text-xs gap-1 rounded-md",
      sm: "h-8 px-3 text-sm gap-1.5 rounded-lg",
      md: "h-10 px-4 text-sm gap-2 rounded-lg",
      lg: "h-11 px-5 text-base gap-2 rounded-xl",
    };

    const variants = {
      primary:
        "bg-[var(--color-accent)] text-white shadow-sm hover:opacity-90 active:scale-[0.98] active:opacity-95",
      secondary:
        "bg-[var(--color-surface-raised)] text-[var(--color-text)] border border-[var(--color-border)] hover:border-[var(--color-text-muted)] hover:bg-[var(--color-surface)]",
      ghost:
        "text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface-raised)]",
      outline:
        "border border-[var(--color-accent)] text-[var(--color-accent)] hover:bg-[var(--color-accent)] hover:text-white",
      destructive:
        "bg-red-600 text-white shadow-sm hover:bg-red-700 active:scale-[0.98]",
    };

    return (
      <button
        ref={ref}
        disabled={disabled || loading}
        className={cn(
          "inline-flex items-center justify-center font-medium transition-all duration-150",
          "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)] focus-visible:ring-offset-2",
          "disabled:pointer-events-none disabled:opacity-40 select-none",
          sizes[size],
          variants[variant],
          className
        )}
        {...props}
      >
        {loading && <Spinner size="xs" className="text-current" />}
        {children}
      </button>
    );
  }
);
Button.displayName = "Button";
