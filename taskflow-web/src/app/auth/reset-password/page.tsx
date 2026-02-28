"use client";

import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { toast } from "sonner";
import { Suspense } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";

const schema = z
  .object({
    newPassword: z
      .string()
      .min(8, "Mínimo 8 caracteres")
      .regex(/[A-Z]/, "Precisa de ao menos uma maiúscula")
      .regex(/[0-9]/, "Precisa de ao menos um número"),
    confirmPassword: z.string(),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    message: "As senhas não coincidem",
    path: ["confirmPassword"],
  });

type FormData = z.infer<typeof schema>;

function ResetPasswordForm() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const token = searchParams.get("token");

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  if (!token) {
    return (
      <div className="space-y-4">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Link inválido
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Este link de redefinição de senha é inválido ou expirou.
        </p>
        <Link
          href="/auth/forgot-password"
          className="block text-sm font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
        >
          Solicitar novo link
        </Link>
      </div>
    );
  }

  async function onSubmit(data: FormData) {
    try {
      await apiClient.post("/auth/reset-password", {
        token,
        newPassword: data.newPassword,
      });
      toast.success("Senha redefinida com sucesso!");
      router.push("/auth/login");
    } catch (err) {
      toast.error(getErrorMessage(err) || "Link inválido ou expirado");
    }
  }

  return (
    <div className="space-y-8">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Redefinir senha
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Crie uma nova senha para sua conta.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
        <div className="space-y-1.5">
          <Label htmlFor="newPassword" required>
            Nova senha
          </Label>
          <Input
            id="newPassword"
            type="password"
            autoComplete="new-password"
            placeholder="••••••••"
            error={errors.newPassword?.message}
            {...register("newPassword")}
          />
          <p className="text-xs text-[var(--color-text-muted)]">
            Mínimo 8 caracteres, uma maiúscula e um número.
          </p>
        </div>

        <div className="space-y-1.5">
          <Label htmlFor="confirmPassword" required>
            Confirmar senha
          </Label>
          <Input
            id="confirmPassword"
            type="password"
            autoComplete="new-password"
            placeholder="••••••••"
            error={errors.confirmPassword?.message}
            {...register("confirmPassword")}
          />
        </div>

        <Button type="submit" className="w-full" loading={isSubmitting}>
          Redefinir senha
        </Button>
      </form>
    </div>
  );
}

export default function ResetPasswordPage() {
  return (
    <Suspense
      fallback={
        <div className="space-y-4 animate-pulse">
          <div className="h-9 bg-[var(--color-border)] rounded w-48" />
          <div className="h-4 bg-[var(--color-border)] rounded w-64" />
        </div>
      }
    >
      <ResetPasswordForm />
    </Suspense>
  );
}
