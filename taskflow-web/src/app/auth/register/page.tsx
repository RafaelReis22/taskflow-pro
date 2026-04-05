"use client";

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

const schema = z.object({
  name: z.string().min(2, "Nome muito curto"),
  organizationName: z.string().min(2, "Nome da organização muito curto"),
  email: z.string().email("E-mail inválido"),
  password: z
    .string()
    .min(8, "Mínimo 8 caracteres")
    .regex(/[A-Z]/, "Precisa de ao menos uma maiúscula")
    .regex(/[0-9]/, "Precisa de ao menos um número"),
});

type FormData = z.infer<typeof schema>;

export default function RegisterPage() {
  const router = useRouter();
  const setUser = useAuthStore((s) => s.setUser);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  async function onSubmit(data: FormData) {
    try {
      const response = await apiClient.post<{ user: User }>("/auth/register", data);
      setUser(response.data.user);
      router.push("/dashboard");
      router.refresh();
    } catch (err) {
      toast.error(getErrorMessage(err) || "Erro ao criar conta");
    }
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

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-4">
        <div className="space-y-1.5">
          <Label htmlFor="name" required>
            Seu nome
          </Label>
          <Input
            id="name"
            type="text"
            autoComplete="name"
            placeholder="Ana Silva"
            error={errors.name?.message}
            {...register("name")}
          />
        </div>

        <div className="space-y-1.5">
          <Label htmlFor="organizationName" required>
            Nome da organização
          </Label>
          <Input
            id="organizationName"
            type="text"
            placeholder="Minha Empresa Ltda"
            error={errors.organizationName?.message}
            {...register("organizationName")}
          />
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
            Mínimo 8 caracteres, uma maiúscula e um número.
          </p>
        </div>

        <Button type="submit" className="w-full mt-2" loading={isSubmitting}>
          Criar conta grátis
        </Button>
      </form>
    </div>
  );
}
