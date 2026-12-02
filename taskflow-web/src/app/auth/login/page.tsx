"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { apiClient } from "@/lib/api/axios";
import { useAuthStore } from "@/store/auth";
import type { User } from "@/lib/types";
import { getErrorMessage } from "@/lib/utils";
import { takePendingInvite } from "@/lib/pendingInvite";
import { GoogleButton } from "@/components/auth/GoogleButton";

const schema = z.object({
  email: z.string().email("E-mail inválido"),
  password: z.string().min(1, "Senha obrigatória"),
});

type FormData = z.infer<typeof schema>;

interface MfaStep {
  required: true;
  userId: string;
}

export default function LoginPage() {
  const router = useRouter();
  const setUser = useAuthStore((s) => s.setUser);
  const [mfaStep, setMfaStep] = useState<MfaStep | null>(null);
  const [mfaCode, setMfaCode] = useState("");
  const [mfaLoading, setMfaLoading] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  async function onSubmit(data: FormData) {
    try {
      const email = data.email;
      try {
        const ssoRes = await apiClient.get<{ hasSso?: boolean; redirectUrl?: string }>(`/auth/sso/check?email=${encodeURIComponent(email)}`);
        if (ssoRes.data?.hasSso && ssoRes.data?.redirectUrl) {
          window.location.href = ssoRes.data.redirectUrl;
          return;
        }
      } catch {
        // SSO check falhou — prosseguir com login normal
      }

      // apiClient não desembrulha o envelope {success, data, timestamp} do
      // backend — response.data é o corpo inteiro, o valor de verdade fica
      // em response.data.data (mesma convenção usada no resto do app).
      // Antes, response.data?.mfaRequired checava um nível acima do que
      // existia — nunca era true, então a etapa de MFA nunca disparava,
      // mesmo depois do backend passar a implementar o endpoint de verdade.
      interface LoginResponseBody {
        mfaRequired?: boolean;
        userId?: string;
        id?: string;
        firstName?: string;
        lastName?: string;
        email?: string;
        role?: string;
      }
      const response = await apiClient.post<{ data: LoginResponseBody }>("/auth/login", data);
      const body = response.data.data;
      if (body?.mfaRequired && body?.userId) {
        setMfaStep({ required: true, userId: body.userId });
        return;
      }
      if (body?.id) {
        setUser({
          id: body.id,
          email: body.email ?? "",
          name: `${body.firstName ?? ""} ${body.lastName ?? ""}`.trim(),
          firstName: body.firstName ?? "",
          lastName: body.lastName ?? "",
          avatarUrl: null,
          role: (body.role as User["role"]) ?? "USER",
          organizationId: "",
          createdAt: "",
        });
      }
      redirectAfterLogin();
    } catch (err) {
      toast.error(getErrorMessage(err) || "Credenciais inválidas");
    }
  }

  // Se a pessoa chegou aqui vindo de /invite/{token} ou /join/{token}
  // sem conta (cadastro + verificação de e-mail no meio), volta pra lá
  // em vez de cair no dashboard/onboarding como se não tivesse convite
  // nenhum esperando.
  function redirectAfterLogin() {
    const pending = takePendingInvite();
    if (pending) {
      router.push(`/${pending.kind}/${pending.token}`);
    } else {
      router.push("/dashboard");
    }
    router.refresh();
  }

  async function onMfaSubmit() {
    if (!mfaStep || mfaCode.length !== 6) return;
    setMfaLoading(true);
    try {
      interface MfaVerifyUser {
        id: string;
        email: string;
        firstName: string;
        lastName: string;
        avatarUrl: string | null;
        role: string;
      }
      const response = await apiClient.post<{ data: { user: MfaVerifyUser } }>("/auth/mfa/verify", {
        userId: mfaStep.userId,
        code: parseInt(mfaCode, 10),
      });
      const profile = response.data.data.user;
      setUser({
        id: profile.id,
        email: profile.email,
        name: `${profile.firstName} ${profile.lastName}`.trim(),
        firstName: profile.firstName,
        lastName: profile.lastName,
        avatarUrl: profile.avatarUrl,
        role: (profile.role as User["role"]) ?? "USER",
        organizationId: "",
        createdAt: "",
      });
      redirectAfterLogin();
    } catch {
      toast.error("Código inválido. Tente novamente.");
    } finally {
      setMfaLoading(false);
    }
  }


  if (mfaStep) {
    return (
      <div className="space-y-8">
        <div className="space-y-2">
          <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
            Verificação em 2 etapas
          </h1>
          <p className="text-[var(--color-text-muted)]">
            Abra seu app de autenticação e insira o código de 6 dígitos.
          </p>
        </div>
        <div className="space-y-5">
          <input
            type="text"
            inputMode="numeric"
            maxLength={6}
            placeholder="000000"
            value={mfaCode}
            autoFocus
            onChange={e => setMfaCode(e.target.value.replace(/\D/g, ""))}
            className="w-full rounded-md border border-[var(--color-border)] bg-[var(--color-surface)] px-4 py-3 text-center font-mono text-2xl tracking-[0.5em] text-[var(--color-text)]"
          />
          <Button
            type="button"
            className="w-full"
            loading={mfaLoading}
            disabled={mfaCode.length !== 6}
            onClick={onMfaSubmit}
          >
            Verificar
          </Button>
          <button
            type="button"
            onClick={() => { setMfaStep(null); setMfaCode(""); }}
            className="w-full text-sm text-[var(--color-text-muted)] hover:underline"
          >
            Voltar ao login
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Entrar
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Não tem conta?{" "}
          <Link
            href="/auth/register"
            className="font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
          >
            Criar conta
          </Link>
        </p>
      </div>

      <GoogleButton />

      {/* Separador */}
      <div className="flex items-center gap-3">
        <div className="flex-1 h-px bg-[var(--color-border)]" />
        <span className="text-xs text-[var(--color-text-muted)] shrink-0">ou</span>
        <div className="flex-1 h-px bg-[var(--color-border)]" />
      </div>

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
        <div className="space-y-1.5">
          <Label htmlFor="email" required>
            E-mail
          </Label>
          <Input
            id="email"
            type="email"
            autoComplete="email"
            placeholder="voce@empresa.com"
            error={errors.email?.message}
            {...register("email")}
          />
        </div>

        <div className="space-y-1.5">
          <div className="flex items-center justify-between">
            <Label htmlFor="password" required>
              Senha
            </Label>
            <Link
              href="/auth/forgot-password"
              className="text-xs text-[var(--color-text-muted)] hover:text-[var(--color-accent)] underline-offset-4 hover:underline"
            >
              Esqueceu a senha?
            </Link>
          </div>
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            placeholder="••••••••"
            error={errors.password?.message}
            {...register("password")}
          />
        </div>

        <Button type="submit" className="w-full" loading={isSubmitting}>
          Entrar
        </Button>
      </form>
    </div>
  );
}
