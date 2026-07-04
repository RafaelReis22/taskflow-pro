"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Users, X } from "lucide-react";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";

interface ProjectMember {
  id: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  role: "MANAGER" | "MEMBER" | "VIEWER";
}

interface OrgMember {
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
}

const ROLE_LABELS: Record<ProjectMember["role"], string> = {
  MANAGER: "Gerente",
  MEMBER: "Membro",
  VIEWER: "Visualizador",
};

const selectClass =
  "flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]";

interface ProjectMembersDialogProps {
  open: boolean;
  onClose: () => void;
  orgId: string;
  projectId: string;
}

export function ProjectMembersDialog({ open, onClose, orgId, projectId }: ProjectMembersDialogProps) {
  const qc = useQueryClient();
  const [selectedUserId, setSelectedUserId] = useState("");
  const [selectedRole, setSelectedRole] = useState<ProjectMember["role"]>("MEMBER");
  const [removeTarget, setRemoveTarget] = useState<ProjectMember | null>(null);

  const { data: members, isLoading: loadingMembers } = useQuery({
    queryKey: ["project-members", orgId, projectId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: ProjectMember[] }>(
        `/organizations/${orgId}/projects/${projectId}/members`
      );
      return res.data.data;
    },
    enabled: open,
  });

  const { data: orgMembers } = useQuery({
    queryKey: ["members", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: OrgMember[] }>(`/organizations/${orgId}/members`);
      return res.data.data;
    },
    enabled: open,
  });

  const availableToAdd = (orgMembers ?? []).filter(
    (om) => !members?.some((pm) => pm.userId === om.userId)
  );

  const addMutation = useMutation({
    mutationFn: async () => {
      await apiClient.post(`/organizations/${orgId}/projects/${projectId}/members`, {
        userId: selectedUserId,
        role: selectedRole,
      });
    },
    onSuccess: () => {
      toast.success("Membro adicionado ao projeto");
      qc.invalidateQueries({ queryKey: ["project-members", orgId, projectId] });
      setSelectedUserId("");
      setSelectedRole("MEMBER");
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const removeMutation = useMutation({
    mutationFn: async (targetUserId: string) => {
      await apiClient.delete(`/organizations/${orgId}/projects/${projectId}/members/${targetUserId}`);
    },
    onSuccess: () => {
      toast.success("Membro removido do projeto");
      qc.invalidateQueries({ queryKey: ["project-members", orgId, projectId] });
      setRemoveTarget(null);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  return (
    <>
      <Dialog open={open} onOpenChange={(v) => !v && onClose()}>
        <DialogContent
          className="max-w-lg"
          title="Membros do projeto"
          description="Quem pode ver e trabalhar nas tarefas deste projeto."
        >
          <div className="space-y-5">
            <div className="space-y-1.5">
              <Label>Adicionar membro da organização</Label>
              <div className="flex gap-2">
                <select
                  className={selectClass}
                  value={selectedUserId}
                  onChange={(e) => setSelectedUserId(e.target.value)}
                >
                  <option value="">Selecione um membro…</option>
                  {availableToAdd.map((m) => (
                    <option key={m.userId} value={m.userId}>
                      {m.firstName} {m.lastName}
                    </option>
                  ))}
                </select>
                <select
                  className={selectClass + " w-36 shrink-0"}
                  value={selectedRole}
                  onChange={(e) => setSelectedRole(e.target.value as ProjectMember["role"])}
                >
                  <option value="MANAGER">Gerente</option>
                  <option value="MEMBER">Membro</option>
                  <option value="VIEWER">Visualizador</option>
                </select>
              </div>
              {availableToAdd.length === 0 && !!orgMembers?.length && (
                <p className="text-xs text-[var(--color-text-muted)]">
                  Todos os membros da organização já estão neste projeto.
                </p>
              )}
              <Button
                className="w-full"
                disabled={!selectedUserId}
                loading={addMutation.isPending}
                onClick={() => addMutation.mutate()}
              >
                Adicionar ao projeto
              </Button>
            </div>

            <div className="space-y-1.5 border-t border-[var(--color-border)] pt-4">
              <div className="flex items-center gap-2 mb-2">
                <Users className="size-4 text-[var(--color-text-muted)]" />
                <Label>Membros atuais</Label>
              </div>
              {loadingMembers ? (
                <div className="flex justify-center py-6">
                  <Spinner size="md" />
                </div>
              ) : (
                <ul className="divide-y divide-[var(--color-border)] rounded-lg border border-[var(--color-border)]">
                  {members?.map((m) => (
                    <li key={m.id} className="flex items-center gap-3 px-3 py-2.5">
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium text-[var(--color-text)] truncate">
                          {m.firstName} {m.lastName}
                        </p>
                        <p className="text-xs text-[var(--color-text-muted)] truncate">{m.email}</p>
                      </div>
                      <Badge variant="muted">{ROLE_LABELS[m.role]}</Badge>
                      <button
                        type="button"
                        onClick={() => setRemoveTarget(m)}
                        className="text-[var(--color-text-muted)] hover:text-red-600 dark:hover:text-red-400 transition-colors"
                        aria-label={`Remover ${m.firstName} do projeto`}
                      >
                        <X className="size-4" />
                      </button>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={!!removeTarget}
        onOpenChange={(v) => !v && setRemoveTarget(null)}
        title="Remover do projeto"
        description={
          removeTarget
            ? `${removeTarget.firstName} ${removeTarget.lastName} perderá acesso a este projeto e não poderá mais ser escolhido como responsável de tarefas aqui.`
            : ""
        }
        confirmLabel="Remover"
        variant="destructive"
        loading={removeMutation.isPending}
        onConfirm={() => removeTarget && removeMutation.mutate(removeTarget.userId)}
      />
    </>
  );
}
