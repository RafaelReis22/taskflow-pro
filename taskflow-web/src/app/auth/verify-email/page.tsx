"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";
import { Spinner } from "@/components/ui/spinner";

type Status = "verificando" | "sucesso" | "erro" | "sem-token";

function VerifyEmailContent() {
  const searchParams = useSearchParams();
  const token = searchParams.get("token");
  const [status, setStatus] = useState<Status>(token ? "verificando" : "sem-token");
  const [mensagem, setMensagem] = useState<string | null>(null);
  const chamado = useRef(false);

  useEffect(() => {
    if (!token || chamado.current) return;
    chamado.current = true;

    apiClient
      .get("/auth/verify-email", { params: { token } })
      .then(() => setStatus("sucesso"))
      .catch((err) => {
        setMensagem(getErrorMessage(err) || "Token inválido ou expirado.");
        setStatus("erro");
      });
  }, [token]);

  if (status === "sem-token") {
    return (
      <div className="space-y-4">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Link inválido
        </h1>
        <p className="text-[var(--color-text-muted)]">
          O link de verificação não contém um token válido.
        </p>
        <Link
          href="/auth/login"
          className="block text-sm font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
        >
          ← Voltar ao login
        </Link>
      </div>
    );
  }

  if (status === "verificando") {
    return (
      <div className="space-y-6">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Verificando e-mail…
        </h1>
        <div className="flex items-center gap-3 text-[var(--color-text-muted)]">
          <Spinner size="md" />
          <span>Aguarde um momento.</span>
        </div>
      </div>
    );
  }

  if (status === "erro") {
    return (
      <div className="space-y-6">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Verificação falhou
        </h1>
        <p className="text-[var(--color-text-muted)]">
          {mensagem ?? "Token inválido ou expirado."}
        </p>
        <Link
          href="/auth/login"
          className="block text-sm font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
        >
          ← Voltar ao login
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          E-mail verificado!
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Sua conta foi ativada com sucesso. Você já pode entrar.
        </p>
      </div>

      <Link
        href="/auth/login"
        className="inline-flex items-center justify-center w-full rounded-lg bg-[var(--color-accent)] px-4 py-2.5 text-sm font-medium text-white hover:opacity-90 transition-opacity"
      >
        Ir para o login
      </Link>
    </div>
  );
}

export default function VerifyEmailPage() {
  return (
    <Suspense
      fallback={
        <div className="space-y-4 animate-pulse">
          <div className="h-9 bg-[var(--color-border)] rounded w-48" />
          <div className="h-4 bg-[var(--color-border)] rounded w-64" />
        </div>
      }
    >
      <VerifyEmailContent />
    </Suspense>
  );
}
