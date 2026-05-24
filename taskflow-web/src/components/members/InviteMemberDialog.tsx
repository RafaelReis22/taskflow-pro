"use client";

import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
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

  const { register, handleSubmit, reset, formState: { errors, isSubmitting } } =
    useForm<FormData>({ resolver: zodResolver(schema), defaultValues: { role: "MEMBER" } });

  const inviteMutation = useMutation({
    mutationFn: async (body: FormData) => {
      await apiClient.post(`/organizations/${orgId}/invitations`, body);
    },
    onSuccess: () => {
      toast.success("Convite enviado com sucesso");
      qc.invalidateQueries({ queryKey: ["members", orgId] });
      reset();
      onClose();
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

  return (
    <Dialog open={open} onOpenChange={(v) => !v && onClose()}>
      <DialogContent
        title="Convidar membro"
        description="O usuário receberá um e-mail com o link de acesso."
      >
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
            <Button type="button" variant="ghost" onClick={onClose}>
              Cancelar
            </Button>
            <Button type="submit" loading={isSubmitting}>
              Enviar convite
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
