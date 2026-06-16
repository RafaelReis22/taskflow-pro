"use client";

import { useEffect } from "react";
import { RefreshCw, AlertTriangle } from "lucide-react";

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
    <div
      className="flex min-h-svh flex-col items-center justify-center px-6 text-center"
      style={{ background: "#0A0A0F", color: "#f1f5f9" }}
    >
      <div
        className="pointer-events-none absolute inset-0"
        aria-hidden="true"
        style={{
          background:
            "radial-gradient(ellipse 40% 30% at 50% 30%, oklch(56% 0.15 25 / 0.08), transparent)",
        }}
      />

      <div className="relative">
        <div className="mb-6 flex justify-center">
          <div className="flex h-14 w-14 items-center justify-center rounded-2xl border border-red-500/20 bg-red-500/10">
            <AlertTriangle className="h-6 w-6 text-red-400" />
          </div>
        </div>

        <h1 className="mb-3 text-2xl font-bold text-slate-100">Algo deu errado</h1>
        <p className="mb-8 max-w-sm text-sm leading-relaxed text-slate-500">
          Ocorreu um erro inesperado. Nossa equipe foi notificada. Tente novamente
          ou entre em contato com o suporte se o problema persistir.
        </p>

        {error.digest && (
          <p className="mb-6 font-mono text-xs text-slate-700">
            Código: {error.digest}
          </p>
        )}

        <button
          type="button"
          onClick={reset}
          className="inline-flex items-center gap-2 rounded-xl bg-slate-800 px-6 py-3 text-sm font-semibold text-slate-200 transition hover:bg-slate-700 hover:text-white border border-slate-700"
        >
          <RefreshCw className="h-4 w-4" />
          Tentar novamente
        </button>
      </div>
    </div>
  );
}
