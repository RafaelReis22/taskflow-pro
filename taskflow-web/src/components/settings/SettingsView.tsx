"use client";

import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation } from "@tanstack/react-query";
import { toast } from "sonner";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Avatar } from "@/components/ui/avatar";
import { Tabs, TabsList, TabsTrigger, TabsContent } from "@/components/ui/tabs";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useAuthStore } from "@/store/auth";
import { getErrorMessage } from "@/lib/utils";

const profileSchema = z.object({
  firstName: z.string().min(1, "Nome muito curto"),
  lastName: z.string().min(1, "Sobrenome muito curto"),
});

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, "Senha atual obrigatória"),
    newPassword: z
      .string()
      .min(8, "Mínimo 8 caracteres")
      .regex(/[A-Z]/, "Precisa de ao menos uma maiúscula")
      .regex(/[0-9]/, "Precisa de ao menos um número"),
    confirmPassword: z.string(),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    path: ["confirmPassword"],
    message: "Senhas não coincidem",
  });

type ProfileForm = z.infer<typeof profileSchema>;
type PasswordForm = z.infer<typeof passwordSchema>;

export function SettingsView() {
  const { user } = useCurrentUser();
  const setUser = useAuthStore((s) => s.setUser);

  const profileForm = useForm<ProfileForm>({
    resolver: zodResolver(profileSchema),
    values: { firstName: user?.firstName ?? "", lastName: user?.lastName ?? "" },
  });

  const passwordForm = useForm<PasswordForm>({
    resolver: zodResolver(passwordSchema),
  });

  // Endpoint e formato de corpo corretos são /users/me/profile (firstName +
  // lastName) — não existe /users/me nem um campo "name" único no backend;
  // essa tela ainda apontava pro endpoint errado, então salvar o perfil
  // aqui sempre falhava silenciosamente antes desse fix.
  const updateProfileMutation = useMutation({
    mutationFn: async (data: ProfileForm) => {
      const res = await apiClient.patch("/users/me/profile", data);
      return res.data.data;
    },
    onSuccess: (updated) => {
      toast.success("Perfil atualizado");
      if (user) setUser({ ...user, ...updated });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const updatePasswordMutation = useMutation({
    mutationFn: async (data: PasswordForm) => {
      await apiClient.post("/users/me/password", {
        currentPassword: data.currentPassword,
        newPassword: data.newPassword,
      });
    },
    onSuccess: () => {
      toast.success("Senha alterada com sucesso");
      passwordForm.reset();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <div className="space-y-6 max-w-2xl">
      <div className="relative overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <h2 className="relative text-xl font-bold text-[var(--color-text)]">Configurações</h2>
        <p className="relative text-sm text-[var(--color-text-muted)]">
          Gerencie seu perfil e preferências da conta.
        </p>
      </div>

      <Tabs defaultValue="profile">
        <TabsList>
          <TabsTrigger value="profile">Perfil</TabsTrigger>
          <TabsTrigger value="security">Segurança</TabsTrigger>
        </TabsList>

        <TabsContent value="profile" className="mt-4 space-y-4">
          <Card elevated>
            <CardHeader>
              <CardTitle>Informações pessoais</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="flex items-center gap-4 mb-6">
                <Avatar src={user?.avatarUrl} name={user?.name} size="xl" />
                <div>
                  <p className="font-medium text-[var(--color-text)]">{user?.name}</p>
                  <p className="text-sm text-[var(--color-text-muted)]">{user?.email}</p>
                </div>
              </div>
              <form
                onSubmit={profileForm.handleSubmit((d) => updateProfileMutation.mutateAsync(d))}
                className="space-y-4"
              >
                <div className="grid grid-cols-2 gap-4">
                  <div className="space-y-1.5">
                    <Label htmlFor="settings-first-name" required>
                      Nome
                    </Label>
                    <Input
                      id="settings-first-name"
                      error={profileForm.formState.errors.firstName?.message}
                      {...profileForm.register("firstName")}
                    />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="settings-last-name" required>
                      Sobrenome
                    </Label>
                    <Input
                      id="settings-last-name"
                      error={profileForm.formState.errors.lastName?.message}
                      {...profileForm.register("lastName")}
                    />
                  </div>
                </div>
                <div className="space-y-1.5">
                  <Label>E-mail</Label>
                  <Input value={user?.email ?? ""} disabled />
                  <p className="text-xs text-[var(--color-text-muted)]">
                    O e-mail não pode ser alterado.
                  </p>
                </div>
                <Button
                  type="submit"
                  loading={profileForm.formState.isSubmitting}
                >
                  Salvar alterações
                </Button>
              </form>
            </CardContent>
          </Card>
        </TabsContent>

        <TabsContent value="security" className="mt-4">
          <Card elevated>
            <CardHeader>
              <CardTitle>Alterar senha</CardTitle>
            </CardHeader>
            <CardContent>
              <form
                onSubmit={passwordForm.handleSubmit((d) => updatePasswordMutation.mutateAsync(d))}
                className="space-y-4"
              >
                <div className="space-y-1.5">
                  <Label htmlFor="current-password" required>
                    Senha atual
                  </Label>
                  <Input
                    id="current-password"
                    type="password"
                    autoComplete="current-password"
                    error={passwordForm.formState.errors.currentPassword?.message}
                    {...passwordForm.register("currentPassword")}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="new-password" required>
                    Nova senha
                  </Label>
                  <Input
                    id="new-password"
                    type="password"
                    autoComplete="new-password"
                    error={passwordForm.formState.errors.newPassword?.message}
                    {...passwordForm.register("newPassword")}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="confirm-password" required>
                    Confirmar nova senha
                  </Label>
                  <Input
                    id="confirm-password"
                    type="password"
                    autoComplete="new-password"
                    error={passwordForm.formState.errors.confirmPassword?.message}
                    {...passwordForm.register("confirmPassword")}
                  />
                </div>
                <Button
                  type="submit"
                  loading={passwordForm.formState.isSubmitting}
                >
                  Alterar senha
                </Button>
              </form>
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
    </div>
  );
}
