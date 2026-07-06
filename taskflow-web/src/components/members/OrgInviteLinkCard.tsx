"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Check, Copy, Link2, RefreshCw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Spinner } from "@/components/ui/spinner";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";

interface OrgInviteLink {
  enabled: boolean;
  inviteLink: string;
}

interface OrgInviteLinkCardProps {
  orgId: string;
}

// Complementa o convite por e-mail (InviteMemberDialog) — um link único
// e reutilizável da organização, sempre papel Membro, pra compartilhar
// por qualquer canal (WhatsApp, Slack) sem precisar saber o e-mail de
// quem vai entrar com antecedência.
export function OrgInviteLinkCard({ orgId }: OrgInviteLinkCardProps) {
  const qc = useQueryClient();
  const [copied, setCopied] = useState(false);
  const [confirmRegenerate, setConfirmRegenerate] = useState(false);
  const queryKey = ["org-invite-link", orgId];

  const { data: link, isLoading } = useQuery({
    queryKey,
    queryFn: async () => {
      const res = await apiClient.get<{ data: OrgInviteLink }>(
        `/organizations/${orgId}/invite-link`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const toggleMutation = useMutation({
    mutationFn: async (enabled: boolean) => {
      await apiClient.put(`/organizations/${orgId}/invite-link/enabled`, { enabled });
    },
    onSuccess: () => qc.invalidateQueries({ queryKey }),
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const regenerateMutation = useMutation({
    mutationFn: async () => {
      await apiClient.post(`/organizations/${orgId}/invite-link/regenerate`);
    },
    onSuccess: () => {
      toast.success("Link regenerado — o link antigo não funciona mais");
      qc.invalidateQueries({ queryKey });
      setConfirmRegenerate(false);
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  async function copyLink() {
    if (!link) return;
    await navigator.clipboard.writeText(link.inviteLink);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  if (isLoading || !link) {
    return (
      <div className="flex items-center justify-center rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] py-6">
        <Spinner size="sm" />
      </div>
    );
  }

  const whatsappHref = `https://wa.me/?text=${encodeURIComponent(
    `Você foi convidado para o TaskFlow Pro! Entre por aqui: ${link.inviteLink}`
  )}`;

  return (
    <>
      <div className="space-y-3 rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] p-5">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <Link2 className="size-4 text-[var(--color-text-muted)]" />
            <h3 className="text-sm font-semibold text-[var(--color-text)]">
              Link de convite da organização
            </h3>
          </div>
          <label className="flex items-center gap-2 text-xs text-[var(--color-text-muted)] cursor-pointer">
            {link.enabled ? "Ativo" : "Desativado"}
            <input
              type="checkbox"
              checked={link.enabled}
              onChange={(e) => toggleMutation.mutate(e.target.checked)}
              disabled={toggleMutation.isPending}
              className="size-4 accent-[var(--color-accent)]"
            />
          </label>
        </div>

        <p className="text-xs text-[var(--color-text-muted)]">
          Qualquer pessoa com este link entra como Membro, sem precisar convidar por e-mail
          individualmente. Desative ou regenere a qualquer momento.
        </p>

        <div className="flex gap-2">
          <input
            readOnly
            value={link.enabled ? link.inviteLink : "Link desativado"}
            className="w-full px-3 py-2 rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] text-xs text-[var(--color-text)] disabled:opacity-50"
            disabled={!link.enabled}
          />
          <Button
            type="button"
            variant="outline"
            onClick={copyLink}
            disabled={!link.enabled}
            className="shrink-0"
          >
            {copied ? <Check className="size-4" /> : <Copy className="size-4" />}
          </Button>
        </div>

        <div className="flex gap-2">
          <a
            href={link.enabled ? whatsappHref : undefined}
            target="_blank"
            rel="noopener noreferrer"
            aria-disabled={!link.enabled}
            className={`flex-1 flex items-center justify-center gap-2 py-2 px-4 rounded-lg font-medium text-sm text-white transition-opacity ${
              link.enabled ? "bg-[#25D366] hover:opacity-90" : "bg-[#25D366]/40 pointer-events-none"
            }`}
          >
            Enviar pelo WhatsApp
          </a>
          <Button
            type="button"
            variant="ghost"
            onClick={() => setConfirmRegenerate(true)}
            className="shrink-0"
          >
            <RefreshCw className="size-4" />
            Regenerar
          </Button>
        </div>
      </div>

      <ConfirmDialog
        open={confirmRegenerate}
        onOpenChange={setConfirmRegenerate}
        title="Regenerar link de convite"
        description="O link atual para de funcionar imediatamente. Qualquer pessoa que ainda não entrou usando ele vai precisar do link novo."
        confirmLabel="Regenerar"
        variant="destructive"
        loading={regenerateMutation.isPending}
        onConfirm={() => regenerateMutation.mutate()}
      />
    </>
  );
}
