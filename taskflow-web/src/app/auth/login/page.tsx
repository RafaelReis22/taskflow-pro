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

const schema = z.object({
  email: z.string().email("E-mail inválido"),
  password: z.string().min(1, "Senha obrigatória"),
});

type FormData = z.infer<typeof schema>;

function GoogleIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
      <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#4285F4" />
      <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#34A853" />
      <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" fill="#FBBC05" />
      <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#EA4335" />
    </svg>
  );
}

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

  function handleGoogleLogin() {
    window.location.href = "/api/auth/oauth2/google";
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
            className="w-full px-4 py-3 border border-slate-300 rounded-lg text-center text-2xl tracking-[0.5em] font-mono"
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

      {/* Botão Google */}
      <button
        type="button"
        onClick={handleGoogleLogin}
        className="w-full flex items-center justify-center gap-3 px-4 py-2.5 bg-white border border-slate-300 rounded-lg text-sm font-medium text-slate-700 hover:bg-slate-50 transition-colors shadow-sm"
      >
        <GoogleIcon />
        Continuar com Google
      </button>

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
