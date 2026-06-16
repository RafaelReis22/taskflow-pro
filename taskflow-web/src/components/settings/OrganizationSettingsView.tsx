"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Loader2, AlertTriangle } from "lucide-react";
import { useRouter } from "next/navigation";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useOrgStore } from "@/store/org";
import { getErrorMessage } from "@/lib/utils";
import type { Organization } from "@/lib/types";

const nameSchema = z.object({
  name: z.string().min(2, "Nome deve ter ao menos 2 caracteres"),
});

type NameForm = z.infer<typeof nameSchema>;

const PLAN_LABELS: Record<string, string> = {
  FREE: "Gratuito",
  PRO: "Pro",
  BUSINESS: "Business",
  ENTERPRISE: "Enterprise",
};

const PLAN_COLORS: Record<string, string> = {
  FREE: "bg-slate-100 text-slate-700",
  PRO: "bg-indigo-100 text-indigo-700",
  BUSINESS: "bg-violet-100 text-violet-700",
  ENTERPRISE: "bg-amber-100 text-amber-700",
};

export function OrganizationSettingsView() {
  const { user } = useCurrentUser();
  const orgId = user?.organizationId;
  const setCurrentOrg = useOrgStore((s) => s.setCurrentOrg);
  const queryClient = useQueryClient();
  const router = useRouter();

  const [showDeleteModal, setShowDeleteModal] = useState(false);
  const [deleteSlug, setDeleteSlug] = useState("");

  const { data: org, isLoading } = useQuery({
    queryKey: ["organization", orgId],
    queryFn: async () => {
      const res = await apiClient.get<Organization>(`/organizations/${orgId}`);
      return res.data;
    },
    enabled: !!orgId,
  });

  const nameForm = useForm<NameForm>({
    resolver: zodResolver(nameSchema),
    values: { name: org?.name ?? "" },
  });

  const updateOrg = useMutation({
    mutationFn: async (data: NameForm) => {
      const res = await apiClient.patch<Organization>(`/organizations/${orgId}`, data);
      return res.data;
    },
    onSuccess: (updated) => {
      toast.success("Organização atualizada");
      setCurrentOrg(updated);
      void queryClient.invalidateQueries({ queryKey: ["organization", orgId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const deleteOrg = useMutation({
    mutationFn: async () => {
      await apiClient.delete(`/organizations/${orgId}`);
    },
    onSuccess: () => {
      toast.success("Organização deletada");
      router.push("/auth/login");
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  if (isLoading) {
    return <div className="flex h-64 items-center justify-center"><Spinner size="lg" /></div>;
  }

  const plan = org?.plan ?? "FREE";
  const slugGuess = org?.name?.toLowerCase().replace(/[^a-z0-9]/g, "-") ?? "";

  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h2 className="text-xl font-bold text-[var(--color-text)]">Organização</h2>
        <p className="text-sm text-[var(--color-text-muted)] mt-1">
          Gerencie as configurações da sua organização.
        </p>
      </div>

      {/* Plano atual */}
      <Card elevated>
        <CardContent className="flex items-center justify-between py-5">
          <div>
            <p className="text-sm font-medium text-[var(--color-text)]">Plano atual</p>
            <p className="text-xs text-[var(--color-text-muted)] mt-0.5">
              Gerencie sua assinatura na página de billing.
            </p>
          </div>
          <span className={`text-sm font-semibold px-3 py-1 rounded-full ${PLAN_COLORS[plan] ?? PLAN_COLORS.FREE}`}>
            {PLAN_LABELS[plan] ?? plan}
          </span>
        </CardContent>
      </Card>

      {/* Nome */}
      <Card elevated>
        <CardHeader>
          <CardTitle>Informações da organização</CardTitle>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={nameForm.handleSubmit((d) => updateOrg.mutate(d))}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="orgName">Nome da organização</Label>
              <Input
                id="orgName"
                {...nameForm.register("name")}
                placeholder="Nome da organização"
              />
              {nameForm.formState.errors.name && (
                <p className="text-xs text-red-500">{nameForm.formState.errors.name.message}</p>
              )}
            </div>
            <div className="space-y-1.5">
              <Label>Slug (URL)</Label>
              <Input value={slugGuess} disabled readOnly />
              <p className="text-xs text-[var(--color-text-muted)]">
                O slug é gerado automaticamente e não pode ser alterado.
              </p>
            </div>
            <Button type="submit" disabled={updateOrg.isPending}>
              {updateOrg.isPending && <Loader2 className="size-4 animate-spin mr-2" />}
              Salvar
            </Button>
          </form>
        </CardContent>
      </Card>

      {/* Zona de perigo */}
      <Card className="border-red-200">
        <CardHeader>
          <CardTitle className="text-red-600 flex items-center gap-2">
            <AlertTriangle className="size-4" />
            Zona de perigo
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          <p className="text-sm text-[var(--color-text-muted)]">
            Deletar a organização é uma ação irreversível. Todos os projetos, tarefas e dados serão permanentemente removidos.
          </p>
          <Button
            variant="destructive"
            onClick={() => setShowDeleteModal(true)}
          >
            Deletar organização
          </Button>
        </CardContent>
      </Card>

      {/* Modal de confirmação */}
      {showDeleteModal && (
        <div className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl shadow-2xl w-full max-w-md p-6 space-y-4">
            <div className="flex items-center gap-3">
              <div className="size-10 rounded-full bg-red-100 flex items-center justify-center">
                <AlertTriangle className="size-5 text-red-600" />
              </div>
              <div>
                <h3 className="font-semibold text-slate-900">Deletar organização</h3>
                <p className="text-sm text-slate-500">Esta ação não pode ser desfeita.</p>
              </div>
            </div>
            <p className="text-sm text-slate-600">
              Para confirmar, digite o nome da organização abaixo:
            </p>
            <Input
              value={deleteSlug}
              onChange={(e) => setDeleteSlug(e.target.value)}
              placeholder={org?.name ?? ""}
            />
            <div className="flex gap-3">
              <Button
                variant="destructive"
                disabled={deleteSlug !== org?.name || deleteOrg.isPending}
                onClick={() => deleteOrg.mutate()}
                className="flex-1"
              >
                {deleteOrg.isPending && <Loader2 className="size-4 animate-spin mr-2" />}
                Confirmar exclusão
              </Button>
              <Button
                variant="outline"
                onClick={() => { setShowDeleteModal(false); setDeleteSlug(""); }}
                className="flex-1"
              >
                Cancelar
              </Button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
