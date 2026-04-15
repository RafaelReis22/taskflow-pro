"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import Link from "next/link";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";

const schema = z.object({
  email: z.string().email("E-mail inválido"),
});

type FormData = z.infer<typeof schema>;

export default function ForgotPasswordPage() {
  const [enviado, setEnviado] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({ resolver: zodResolver(schema) });

  async function onSubmit(data: FormData) {
    try {
      await apiClient.post("/auth/forgot-password", data);
      setEnviado(true);
    } catch (err) {
      toast.error(getErrorMessage(err) || "Erro ao enviar e-mail");
    }
  }

  if (enviado) {
    return (
      <div className="space-y-6">
        <div className="space-y-2">
          <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
            Verifique seu e-mail
          </h1>
          <p className="text-[var(--color-text-muted)] leading-relaxed">
            Se este e-mail estiver cadastrado, você receberá um link para redefinir
            sua senha nos próximos minutos.
          </p>
        </div>

        <p className="text-sm text-[var(--color-text-muted)]">
          Não recebeu?{" "}
          <button
            type="button"
            onClick={() => setEnviado(false)}
            className="font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
          >
            Tentar novamente
          </button>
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
    <div className="space-y-8">
      <div className="space-y-2">
        <h1 className="text-3xl font-bold tracking-tight text-[var(--color-text)]">
          Esqueceu a senha?
        </h1>
        <p className="text-[var(--color-text-muted)]">
          Informe seu e-mail e enviaremos um link para redefinir sua senha.
        </p>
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

        <Button type="submit" className="w-full" loading={isSubmitting}>
          Enviar link de redefinição
        </Button>
      </form>

      <Link
        href="/auth/login"
        className="block text-sm font-medium text-[var(--color-accent)] hover:underline underline-offset-4"
      >
        ← Voltar ao login
      </Link>
    </div>
  );
}
