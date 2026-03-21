"use client";

import { useEffect } from "react";
import { Button } from "@/components/ui/button";

export default function GlobalError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="flex min-h-svh flex-col items-center justify-center gap-6 bg-[var(--color-surface)] px-4 text-center">
      <div className="size-16 rounded-2xl bg-red-50 flex items-center justify-center dark:bg-red-950">
        <span className="text-2xl" role="img" aria-label="erro">⚠️</span>
      </div>
      <div className="space-y-2">
        <h1 className="text-2xl font-semibold text-[var(--color-text)]">
          Algo deu errado
        </h1>
        <p className="text-[var(--color-text-muted)] max-w-sm">
          Ocorreu um erro inesperado. Tente novamente ou entre em contato com o suporte.
        </p>
      </div>
      <Button onClick={reset} variant="secondary">
        Tentar novamente
      </Button>
    </div>
  );
}
