"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Check, Copy } from "lucide-react";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";
import { useRouter } from "next/navigation";

const schema = z.object({
  email: z.string().email("E-mail inválido"),
  role: z.enum(["ADMIN", "MEMBER"]),
});
type FormData = z.infer<typeof schema>;

const selectClass =
  "flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]";

interface InviteMemberDialogProps {
  open: boolean;
  orgId: string;
  onClose: () => void;
}

export function InviteMemberDialog({ open, orgId, onClose }: InviteMemberDialogProps) {
  const qc = useQueryClient();
  const router = useRouter();
  const [sentLink, setSentLink] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } =
    useForm<FormData>({ resolver: zodResolver(schema), defaultValues: { role: "MEMBER" } });

  const inviteMutation = useMutation({
    mutationFn: async (body: FormData) => {
      const res = await apiClient.post<{ data: { inviteLink: string } }>(
        `/organizations/${orgId}/invitations`,
        body
      );
      return res.data.data.inviteLink;
    },
    onSuccess: (inviteLink) => {
      toast.success("Convite enviado com sucesso");
      qc.invalidateQueries({ queryKey: ["members", orgId] });
      // Fica aberto mostrando o link em vez de fechar direto — o e-mail
      // pode demorar, cair em spam, ou nem chegar (provedores bloqueiam
      // remetentes novos) — copiar/mandar por WhatsApp é um caminho que
      // não depende de entrega de e-mail nenhuma.
      setSentLink(inviteLink);
    },
    onError: (err: unknown) => {
      const e = err as { response?: { status?: number } };
      if (e?.response?.status === 422) {
        toast.error("Limite de membros atingido no plano atual.", {
          action: {
            label: "Ver planos",
            onClick: () => router.push("/dashboard/billing"),
          },
        });
      } else {
        toast.error(getErrorMessage(err));
      }
    },
  });

  function handleClose() {
    reset();
    setSentLink(null);
    setCopied(false);
    onClose();
  }

  async function copyLink() {
    if (!sentLink) return;
    await navigator.clipboard.writeText(sentLink);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  const whatsappHref = sentLink
    ? `https://wa.me/?text=${encodeURIComponent(
        `Você foi convidado para o TaskFlow Pro! Entre por aqui: ${sentLink}`
      )}`
    : "#";

  return (
    <Dialog open={open} onOpenChange={(v) => !v && handleClose()}>
      <DialogContent
        title="Convidar membro"
        description={
          sentLink
            ? "Convite criado — envie o link por onde for mais rápido."
            : "O usuário receberá um e-mail com o link de acesso."
        }
      >
        {sentLink ? (
          <div className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="invite-link">Link do convite</Label>
              <div className="flex gap-2">
                <Input id="invite-link" readOnly value={sentLink} className="text-xs" />
                <Button type="button" variant="outline" onClick={copyLink} className="shrink-0">
                  {copied ? <Check className="size-4" /> : <Copy className="size-4" />}
                </Button>
              </div>
              <p className="text-xs text-[var(--color-text-muted)]">
                O e-mail pode demorar a chegar (ou cair em spam) — este link funciona
                imediatamente, por qualquer canal.
              </p>
            </div>

            <a
              href={whatsappHref}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center justify-center gap-2 w-full py-2.5 px-4 rounded-lg font-medium text-sm text-white bg-[#25D366] hover:opacity-90 transition-opacity"
            >
              Enviar pelo WhatsApp
            </a>

            <div className="flex justify-end pt-2">
              <Button type="button" onClick={handleClose}>
                Concluir
              </Button>
            </div>
          </div>
        ) : (
          <form
            onSubmit={handleSubmit((d) => inviteMutation.mutateAsync(d))}
            className="space-y-4"
          >
            <div className="space-y-1.5">
              <Label htmlFor="invite-email" required>
                E-mail
              </Label>
              <Input
                id="invite-email"
                type="email"
                placeholder="colaborador@empresa.com"
                error={errors.email?.message}
                {...register("email")}
              />
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="invite-role">Papel</Label>
              <select id="invite-role" {...register("role")} className={selectClass}>
                <option value="MEMBER">Membro</option>
                <option value="ADMIN">Admin</option>
              </select>
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <Button type="button" variant="ghost" onClick={handleClose}>
                Cancelar
              </Button>
              <Button type="submit" loading={isSubmitting}>
                Enviar convite
              </Button>
            </div>
          </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
