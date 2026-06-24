"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import Link from "next/link";
import { toast } from "sonner";
import { CheckCircle2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";
import { trackEvent } from "@/lib/analytics";

// Espelha exatamente as regras do backend (RegisterRequest.java) — divergir
// daqui faz o cadastro sempre falhar com 422.
const schema = z.object({
  firstName: z.string().min(2, "Nome muito curto").max(100),
  lastName: z.string().min(2, "Sobrenome muito curto").max(100),
  email: z.string().email("E-mail inválido"),
  password: z
    .string()
    .min(8, "Mínimo 8 caracteres")
    .regex(/[a-z]/, "Precisa de ao menos uma minúscula")
    .regex(/[A-Z]/, "Precisa de ao menos uma maiúscula")
    .regex(/[0-9]/, "Precisa de ao menos um número")
    .regex(/[@$!%*?&]/, "Precisa de ao menos um caractere especial (@$!%*?&)"),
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

export default function RegisterPage() {
  const [registeredEmail, setRegisteredEmail] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  async function onSubmit(data: FormData) {
    try {
      // O backend não cria sessão no cadastro — exige verificação de e-mail
      // antes do primeiro login (ver AuthService.register).
      await apiClient.post<{ message: string }>("/auth/register", data);
      trackEvent("Signup");
      setRegisteredEmail(data.email);
    } catch (err) {
      toast.error(getErrorMessage(err) || "Erro ao criar conta");
    }
  }

  function handleGoogleLogin() {
    window.location.href = "/api/auth/oauth2/google";
  }

  if (registeredEmail) {
    return (
      <div className="space-y-6 text-center">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-emerald-50 text-emerald-600">
          <CheckCircle2 className="h-7 w-7" />
        </div>
        <div className="space-y-2">
          <h1 className="text-2xl font-bold tracking-tight text-[var(--color-text)]">
            Verifique seu e-mail
          </h1>
          <p className="text-[var(--color-text-muted)]">
            Enviamos um link de confirmação para <strong className="text-[var(--color-text)]">{registeredEmail}</strong>.
            Clique nele para ativar sua conta e poder entrar.
          </p>
        </div>
        <Link
          href="/auth/login"
          className="inline-block font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
        >
          Voltar para o login
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-8">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Criar conta
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Já tem conta?{" "}
          <Link
            href="/auth/login"
            className="font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
          >
            Entrar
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
        <span className="text-xs text-[var(--color-text-muted)] shrink-0">ou cadastre-se com e-mail</span>
        <div className="flex-1 h-px bg-[var(--color-border)]" />
      </div>

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
        <div className="grid grid-cols-2 gap-3">
          <div className="space-y-1.5">
            <Label htmlFor="firstName" required>
              Nome
            </Label>
            <Input
              id="firstName"
              type="text"
              autoComplete="given-name"
              placeholder="Ana"
              error={errors.firstName?.message}
              {...register("firstName")}
            />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="lastName" required>
              Sobrenome
            </Label>
            <Input
              id="lastName"
              type="text"
              autoComplete="family-name"
              placeholder="Silva"
              error={errors.lastName?.message}
              {...register("lastName")}
            />
          </div>
        </div>

        <div className="space-y-1.5">
          <Label htmlFor="email" required>
            E-mail corporativo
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
          <Label htmlFor="password" required>
            Senha
          </Label>
          <Input
            id="password"
            type="password"
            autoComplete="new-password"
            placeholder="••••••••"
            error={errors.password?.message}
            {...register("password")}
          />
          <p className="text-xs text-[var(--color-text-muted)]">
            Mínimo 8 caracteres, com maiúscula, minúscula, número e caractere especial (@$!%*?&amp;).
          </p>
        </div>

        <Button type="submit" className="w-full mt-2" loading={isSubmitting}>
          Criar conta grátis
        </Button>
      </form>
    </div>
  );
}
