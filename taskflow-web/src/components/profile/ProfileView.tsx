"use client";

import { useRef, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Loader2, Eye, EyeOff, KeyRound, Camera } from "lucide-react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { normalizeAvatarSrc } from "@/components/ui/avatar";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useAuthStore } from "@/store/auth";
import { getErrorMessage } from "@/lib/utils";

const ALLOWED_AVATAR_TYPES = ["image/jpeg", "image/png", "image/webp", "image/gif"];
const MAX_AVATAR_BYTES = 5 * 1024 * 1024;

const profileSchema = z.object({
  firstName: z.string().min(1, "Nome obrigatório").max(100),
  lastName: z.string().min(1, "Sobrenome obrigatório").max(100),
});

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, "Senha atual obrigatória"),
    newPassword: z
      .string()
      .min(8, "Mínimo 8 caracteres")
      .regex(/[A-Z]/, "Precisa de ao menos uma letra maiúscula")
      .regex(/[0-9]/, "Precisa de ao menos um número"),
    confirmPassword: z.string(),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    path: ["confirmPassword"],
    message: "Senhas não coincidem",
  });

type ProfileForm = z.infer<typeof profileSchema>;
type PasswordForm = z.infer<typeof passwordSchema>;

function AvatarCircle({ name, avatarUrl }: { name?: string | null; avatarUrl?: string | null }) {
  const initials = name
    ? name.split(" ").map((n) => n[0]).slice(0, 2).join("").toUpperCase()
    : "?";
  const normalizedSrc = normalizeAvatarSrc(avatarUrl);
  if (normalizedSrc) {
    return (
      // eslint-disable-next-line @next/next/no-img-element
      <img
        src={normalizedSrc}
        alt={name ?? "Avatar"}
        className="size-20 rounded-2xl object-cover select-none"
      />
    );
  }
  return (
    <div className="size-20 rounded-2xl bg-[var(--color-accent)] flex items-center justify-center text-white text-2xl font-bold select-none">
      {initials}
    </div>
  );
}

export function ProfileView() {
  const { user } = useCurrentUser();
  const setUser = useAuthStore((s) => s.setUser);
  const queryClient = useQueryClient();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [showPasswordForm, setShowPasswordForm] = useState(false);
  const [showCurrent, setShowCurrent] = useState(false);
  const [showNew, setShowNew] = useState(false);

  const profileForm = useForm<ProfileForm>({
    resolver: zodResolver(profileSchema),
    values: { firstName: user?.firstName ?? "", lastName: user?.lastName ?? "" },
  });

  const passwordForm = useForm<PasswordForm>({
    resolver: zodResolver(passwordSchema),
  });

  const updateProfile = useMutation({
    mutationFn: async (data: ProfileForm) => {
      const res = await apiClient.patch<{ data: { firstName: string; lastName: string } }>(
        "/users/me/profile",
        data
      );
      return res.data.data;
    },
    onSuccess: (updated) => {
      toast.success("Perfil atualizado com sucesso");
      if (user) {
        setUser({
          ...user,
          firstName: updated.firstName,
          lastName: updated.lastName,
          name: `${updated.firstName} ${updated.lastName}`.trim(),
        });
      }
      void queryClient.invalidateQueries({ queryKey: ["users", "me"] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const updatePassword = useMutation({
    mutationFn: async (data: PasswordForm) => {
      await apiClient.post("/users/me/password", {
        currentPassword: data.currentPassword,
        newPassword: data.newPassword,
      });
    },
    onSuccess: () => {
      toast.success("Senha alterada com sucesso");
      passwordForm.reset();
      setShowPasswordForm(false);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const uploadAvatar = useMutation({
    mutationFn: async (file: File) => {
      const formData = new FormData();
      formData.append("file", file);
      const res = await apiClient.post<{ data: { avatarUrl: string | null } }>(
        "/users/me/avatar",
        formData,
        { headers: { "Content-Type": "multipart/form-data" } }
      );
      return res.data.data;
    },
    onSuccess: (updated) => {
      toast.success("Foto de perfil atualizada");
      if (user) setUser({ ...user, avatarUrl: updated.avatarUrl });
      void queryClient.invalidateQueries({ queryKey: ["users", "me"] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  function handleAvatarChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    if (!ALLOWED_AVATAR_TYPES.includes(file.type)) {
      toast.error("Formato não suportado. Use JPEG, PNG, WEBP ou GIF.");
      return;
    }
    if (file.size > MAX_AVATAR_BYTES) {
      toast.error("A foto deve ter no máximo 5 MB.");
      return;
    }
    uploadAvatar.mutate(file);
  }

  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h2 className="text-xl font-bold text-[var(--color-text)]">Meu perfil</h2>
        <p className="text-sm text-[var(--color-text-muted)] mt-1">
          Gerencie suas informações pessoais e segurança da conta.
        </p>
      </div>

      {/* Avatar + identidade */}
      <Card elevated>
        <CardContent className="flex items-center gap-6 py-6">
          <div className="relative shrink-0">
            <AvatarCircle name={user?.name} avatarUrl={user?.avatarUrl} />
            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              disabled={uploadAvatar.isPending}
              aria-label="Trocar foto de perfil"
              className="absolute -bottom-1.5 -right-1.5 flex size-7 items-center justify-center rounded-full bg-[var(--color-accent)] text-white shadow-sm hover:opacity-90 transition-opacity disabled:opacity-50"
            >
              {uploadAvatar.isPending ? (
                <Loader2 className="size-3.5 animate-spin" />
              ) : (
                <Camera className="size-3.5" />
              )}
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept={ALLOWED_AVATAR_TYPES.join(",")}
              onChange={handleAvatarChange}
              className="hidden"
            />
          </div>
          <div>
            <p className="text-lg font-semibold text-[var(--color-text)]">{user?.name ?? "…"}</p>
            <p className="text-sm text-[var(--color-text-muted)]">{user?.email}</p>
            <span className="mt-1 inline-block text-xs font-medium px-2 py-0.5 rounded-full bg-[var(--color-accent)]/10 text-[var(--color-accent)]">
              {user?.role}
            </span>
          </div>
        </CardContent>
      </Card>

      {/* Editar nome */}
      <Card elevated>
        <CardHeader>
          <CardTitle>Informações pessoais</CardTitle>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={profileForm.handleSubmit((d) => updateProfile.mutate(d))}
            className="space-y-4"
          >
            <div className="grid grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <Label htmlFor="firstName">Nome</Label>
                <Input
                  id="firstName"
                  {...profileForm.register("firstName")}
                  placeholder="Seu nome"
                />
                {profileForm.formState.errors.firstName && (
                  <p className="text-xs text-red-500">{profileForm.formState.errors.firstName.message}</p>
                )}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="lastName">Sobrenome</Label>
                <Input
                  id="lastName"
                  {...profileForm.register("lastName")}
                  placeholder="Seu sobrenome"
                />
                {profileForm.formState.errors.lastName && (
                  <p className="text-xs text-red-500">{profileForm.formState.errors.lastName.message}</p>
                )}
              </div>
            </div>
            <div className="space-y-1.5">
              <Label>Email</Label>
              <Input value={user?.email ?? ""} disabled readOnly />
              <p className="text-xs text-[var(--color-text-muted)]">
                O email não pode ser alterado.
              </p>
            </div>
            <Button type="submit" disabled={updateProfile.isPending}>
              {updateProfile.isPending && <Loader2 className="size-4 animate-spin mr-2" />}
              Salvar alterações
            </Button>
          </form>
        </CardContent>
      </Card>

      {/* Segurança */}
      <Card elevated>
        <CardHeader>
          <CardTitle>Segurança</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          {!showPasswordForm ? (
            <Button
              variant="outline"
              onClick={() => setShowPasswordForm(true)}
              className="gap-2"
            >
              <KeyRound className="size-4" />
              Alterar senha
            </Button>
          ) : (
            <form
              onSubmit={passwordForm.handleSubmit((d) => updatePassword.mutate(d))}
              className="space-y-4"
            >
              <div className="space-y-1.5">
                <Label htmlFor="currentPassword">Senha atual</Label>
                <div className="relative">
                  <Input
                    id="currentPassword"
                    type={showCurrent ? "text" : "password"}
                    {...passwordForm.register("currentPassword")}
                    placeholder="••••••••"
                  />
                  <button
                    type="button"
                    onClick={() => setShowCurrent((v) => !v)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[var(--color-text-muted)]"
                    aria-label={showCurrent ? "Ocultar senha" : "Mostrar senha"}
                  >
                    {showCurrent ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
                  </button>
                </div>
                {passwordForm.formState.errors.currentPassword && (
                  <p className="text-xs text-red-500">{passwordForm.formState.errors.currentPassword.message}</p>
                )}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="newPassword">Nova senha</Label>
                <div className="relative">
                  <Input
                    id="newPassword"
                    type={showNew ? "text" : "password"}
                    {...passwordForm.register("newPassword")}
                    placeholder="Mínimo 8 caracteres"
                  />
                  <button
                    type="button"
                    onClick={() => setShowNew((v) => !v)}
                    className="absolute right-3 top-1/2 -translate-y-1/2 text-[var(--color-text-muted)]"
                    aria-label={showNew ? "Ocultar senha" : "Mostrar senha"}
                  >
                    {showNew ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
                  </button>
                </div>
                {passwordForm.formState.errors.newPassword && (
                  <p className="text-xs text-red-500">{passwordForm.formState.errors.newPassword.message}</p>
                )}
              </div>

              <div className="space-y-1.5">
                <Label htmlFor="confirmPassword">Confirmar nova senha</Label>
                <Input
                  id="confirmPassword"
                  type="password"
                  {...passwordForm.register("confirmPassword")}
                  placeholder="Repita a nova senha"
                />
                {passwordForm.formState.errors.confirmPassword && (
                  <p className="text-xs text-red-500">{passwordForm.formState.errors.confirmPassword.message}</p>
                )}
              </div>

              <div className="flex gap-3">
                <Button type="submit" disabled={updatePassword.isPending}>
                  {updatePassword.isPending && <Loader2 className="size-4 animate-spin mr-2" />}
                  Alterar senha
                </Button>
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => { setShowPasswordForm(false); passwordForm.reset(); }}
                >
                  Cancelar
                </Button>
              </div>
            </form>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
