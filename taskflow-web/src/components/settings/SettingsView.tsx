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
  name: z.string().min(2, "Nome muito curto"),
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
    values: { name: user?.name ?? "" },
  });

  const passwordForm = useForm<PasswordForm>({
    resolver: zodResolver(passwordSchema),
  });

  const updateProfileMutation = useMutation({
    mutationFn: async (data: ProfileForm) => {
      const res = await apiClient.patch("/users/me", data);
      return res.data;
    },
    onSuccess: (updated) => {
      toast.success("Perfil atualizado");
      if (user) setUser({ ...user, ...updated });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const updatePasswordMutation = useMutation({
    mutationFn: async (data: PasswordForm) => {
      await apiClient.post("/auth/change-password", {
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
      <div>
        <h2 className="text-xl font-bold text-[var(--color-text)]">Configurações</h2>
        <p className="text-sm text-[var(--color-text-muted)]">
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
                <div className="space-y-1.5">
                  <Label htmlFor="settings-name" required>
                    Nome
                  </Label>
                  <Input
                    id="settings-name"
                    error={profileForm.formState.errors.name?.message}
                    {...profileForm.register("name")}
                  />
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
