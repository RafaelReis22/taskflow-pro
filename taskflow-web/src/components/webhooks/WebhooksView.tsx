"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Plus, Webhook as WebhookIcon, Trash2, ToggleLeft, ToggleRight, Lock } from "lucide-react";
import { toast } from "sonner";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { getErrorMessage } from "@/lib/utils";
import type { Webhook } from "@/lib/types";

// Precisa bater exatamente com o enum WebhookEventType no backend.
const WEBHOOK_EVENTS = [
  "TASK_CREATED",
  "TASK_UPDATED",
  "TASK_DELETED",
  "TASK_ASSIGNED",
  "COMMENT_ADDED",
  "COMMENT_DELETED",
  "PROJECT_CREATED",
  "PROJECT_UPDATED",
  "PROJECT_MEMBER_ADDED",
  "PROJECT_MEMBER_REMOVED",
];

const schema = z.object({
  name: z.string().min(2, "Nome muito curto"),
  url: z.string().url("URL inválida"),
  events: z.array(z.string()).min(1, "Selecione ao menos um evento"),
});
type FormData = z.infer<typeof schema>;

export function WebhooksView() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);

  // A fonte confiável de plano é a assinatura (Subscription), não
  // Organization.plan — esse campo é um enum antigo separado que nunca é
  // sincronizado quando a assinatura muda de plano no Stripe.
  const { data: plan, isLoading: loadingPlan } = useQuery({
    queryKey: ["billing-plan", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: { plan: "FREE" | "PRO" | "BUSINESS" } }>(
        `/billing/subscription/${orgId}`
      );
      return res.data.data.plan;
    },
    enabled: !!orgId,
  });
  const isFreePlan = plan === "FREE";

  const { data, isLoading } = useQuery({
    queryKey: ["webhooks", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Webhook[] }>(
        `/organizations/${orgId}/webhooks`
      );
      return res.data.data;
    },
    enabled: !!orgId && !isFreePlan,
  });

  const {
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: { events: [] },
  });

  const selectedEvents = watch("events");

  function toggleEvent(event: string) {
    const current = selectedEvents;
    if (current.includes(event)) {
      setValue("events", current.filter((e) => e !== event));
    } else {
      setValue("events", [...current, event]);
    }
  }

  const createMutation = useMutation({
    mutationFn: async (body: FormData) => {
      const res = await apiClient.post<{ data: Webhook }>(
        `/organizations/${orgId}/webhooks`,
        body
      );
      return res.data.data;
    },
    onSuccess: () => {
      toast.success("Webhook criado");
      qc.invalidateQueries({ queryKey: ["webhooks", orgId] });
      setOpen(false);
      reset();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const toggleMutation = useMutation({
    mutationFn: async ({ id, status }: { id: string; status: Webhook["status"] }) => {
      await apiClient.put(`/organizations/${orgId}/webhooks/${id}`, { status });
    },
    onSuccess: () => qc.invalidateQueries({ queryKey: ["webhooks", orgId] }),
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const deleteMutation = useMutation({
    mutationFn: async (id: string) => {
      await apiClient.delete(`/organizations/${orgId}/webhooks/${id}`);
    },
    onSuccess: () => {
      toast.success("Webhook removido");
      qc.invalidateQueries({ queryKey: ["webhooks", orgId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  if (loadingPlan || isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  if (isFreePlan) {
    return (
      <div className="space-y-6 max-w-3xl">
        <div className="relative overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
          <div
            className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
            style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
            aria-hidden="true"
          />
          <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
          <h2 className="relative text-xl font-bold text-[var(--color-text)]">Webhooks</h2>
          <p className="relative text-sm text-[var(--color-text-muted)]">
            Receba notificações automáticas em sua URL quando eventos ocorrerem.
          </p>
        </div>
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <div className="flex size-12 items-center justify-center rounded-full bg-[var(--color-accent)]/10 mb-4">
            <Lock className="size-5 text-[var(--color-accent)]" />
          </div>
          <h3 className="text-base font-semibold text-[var(--color-text)]">
            Webhooks são um recurso Pro
          </h3>
          <p className="mt-1 max-w-sm text-sm text-[var(--color-text-muted)]">
            Faça upgrade para o plano Pro para integrar o TaskFlow Pro com outros
            sistemas via webhooks personalizados.
          </p>
          <Link
            href="/dashboard/billing"
            className="mt-6 inline-flex items-center gap-2 rounded-lg bg-[var(--color-accent)] px-4 py-2 text-sm font-medium text-white hover:opacity-90 transition-opacity"
          >
            Ver planos
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="relative flex items-center justify-between overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <div className="relative">
          <h2 className="text-xl font-bold text-[var(--color-text)]">Webhooks</h2>
          <p className="text-sm text-[var(--color-text-muted)]">
            Receba notificações automáticas em sua URL quando eventos ocorrerem.
          </p>
        </div>
        <Dialog open={open} onOpenChange={setOpen}>
          <DialogTrigger asChild>
            <Button size="sm" className="relative">
              <Plus className="size-4" /> Novo webhook
            </Button>
          </DialogTrigger>
          <DialogContent title="Novo webhook" description="Configure uma URL para receber eventos via HTTP POST.">
            <form onSubmit={handleSubmit((d) => createMutation.mutateAsync(d))} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="wh-name" required>
                  Nome
                </Label>
                <Input id="wh-name" placeholder="Meu webhook" error={errors.name?.message} {...register("name")} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="wh-url" required>
                  URL
                </Label>
                <Input id="wh-url" type="url" placeholder="https://meuservidor.com/webhook" error={errors.url?.message} {...register("url")} />
              </div>
              <div className="space-y-2">
                <Label required>Eventos</Label>
                {errors.events && (
                  <p className="text-xs text-red-500">{errors.events.message}</p>
                )}
                <div className="grid grid-cols-2 gap-1.5">
                  {WEBHOOK_EVENTS.map((event) => (
                    <label key={event} className="flex items-center gap-2 cursor-pointer rounded-lg p-2 hover:bg-[var(--color-surface-raised)] transition-colors">
                      <input
                        type="checkbox"
                        checked={selectedEvents.includes(event)}
                        onChange={() => toggleEvent(event)}
                        className="rounded border-[var(--color-border)] accent-[var(--color-accent)]"
                      />
                      <span className="text-xs text-[var(--color-text)]">{event}</span>
                    </label>
                  ))}
                </div>
              </div>
              <div className="flex gap-2 justify-end pt-2">
                <Button type="button" variant="ghost" onClick={() => setOpen(false)}>Cancelar</Button>
                <Button type="submit" loading={isSubmitting}>Criar</Button>
              </div>
            </form>
          </DialogContent>
        </Dialog>
      </div>

      {!data?.length ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <WebhookIcon className="size-10 text-[var(--color-text-muted)] mb-4" />
          <h3 className="text-base font-semibold text-[var(--color-text)]">Nenhum webhook</h3>
          <p className="mt-1 text-sm text-[var(--color-text-muted)]">Crie um webhook para integrar com outros sistemas.</p>
          <Button className="mt-6" size="sm" onClick={() => setOpen(true)}>
            <Plus className="size-4" /> Novo webhook
          </Button>
        </div>
      ) : (
        <Card elevated>
          <ul className="divide-y divide-[var(--color-border)]">
            {data.map((webhook) => (
              <li key={webhook.id} className="flex items-center gap-4 px-5 py-4">
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-2 mb-1">
                    <p className="text-sm font-medium text-[var(--color-text)]">{webhook.name}</p>
                    <Badge variant={webhook.status === "ACTIVE" ? "success" : "muted"}>
                      {webhook.status === "ACTIVE" ? "Ativo" : webhook.status === "FAILED" ? "Falhou" : "Inativo"}
                    </Badge>
                  </div>
                  <p className="text-xs text-[var(--color-text-muted)] truncate">{webhook.url}</p>
                  <div className="flex gap-1 mt-1.5 flex-wrap">
                    {webhook.events.slice(0, 3).map((e) => (
                      <Badge key={e} variant="default" className="text-[10px] px-1.5 py-0">{e}</Badge>
                    ))}
                    {webhook.events.length > 3 && (
                      <Badge variant="muted" className="text-[10px] px-1.5 py-0">+{webhook.events.length - 3}</Badge>
                    )}
                  </div>
                </div>
                <div className="flex items-center gap-1 shrink-0">
                  <button
                    onClick={() =>
                      toggleMutation.mutate({
                        id: webhook.id,
                        status: webhook.status === "ACTIVE" ? "DISABLED" : "ACTIVE",
                      })
                    }
                    className="p-2 rounded-lg text-[var(--color-text-muted)] hover:text-[var(--color-text)] hover:bg-[var(--color-surface-raised)] transition-colors"
                    aria-label={webhook.status === "ACTIVE" ? "Desativar" : "Ativar"}
                  >
                    {webhook.status === "ACTIVE" ? (
                      <ToggleRight className="size-5 text-[var(--color-accent)]" />
                    ) : (
                      <ToggleLeft className="size-5" />
                    )}
                  </button>
                  <button
                    onClick={() => deleteMutation.mutate(webhook.id)}
                    className="p-2 rounded-lg text-[var(--color-text-muted)] hover:text-red-600 hover:bg-red-50 dark:hover:bg-red-950 transition-colors"
                    aria-label="Remover webhook"
                  >
                    <Trash2 className="size-4" />
                  </button>
                </div>
              </li>
            ))}
          </ul>
        </Card>
      )}
    </div>
  );
}
