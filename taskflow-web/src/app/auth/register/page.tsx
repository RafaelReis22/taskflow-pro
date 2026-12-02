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
import { GoogleButton } from "@/components/auth/GoogleButton";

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

      <GoogleButton />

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
