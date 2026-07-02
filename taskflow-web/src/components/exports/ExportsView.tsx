"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Plus, Download, FileText, RefreshCw, Lock } from "lucide-react";
import { toast } from "sonner";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { getErrorMessage, formatDateTime } from "@/lib/utils";
import type { Export, ExportFormat } from "@/lib/types";

const schema = z.object({
  projectId: z.string().min(1, "Selecione um projeto"),
  format: z.enum(["CSV", "JSON", "PDF"]),
});
type FormData = z.infer<typeof schema>;

const statusMeta: Record<
  Export["status"],
  { label: string; variant: "muted" | "info" | "success" | "error" }
> = {
  PENDING: { label: "Aguardando", variant: "muted" },
  PROCESSING: { label: "Processando", variant: "info" },
  DONE: { label: "Concluído", variant: "success" },
  FAILED: { label: "Falhou", variant: "error" },
};

export function ExportsView() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);

  // Mesma ressalva do gate de webhooks: a fonte confiável de plano é a
  // assinatura, não Organization.plan (nunca sincronizado com o Stripe).
  const { data: plan } = useQuery({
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

  const { data: projects } = useQuery({
    queryKey: ["projects", orgId, "list"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: { id: string; name: string }[] }>(
        `/organizations/${orgId}/projects`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  // A listagem de exportações é por organização, mas a rota no backend
  // exige um projectId no path (o filtro real é só por orgId — o backend
  // ignora esse projectId ao consultar). Usa o primeiro projeto disponível
  // só para satisfazer a URL.
  const anyProjectId = projects?.[0]?.id;

  const { data: exports, isLoading } = useQuery({
    queryKey: ["exports", orgId],
    queryFn: async () => {
      // Este endpoint não usa o envelope ApiResponse — retorna a lista direto.
      const res = await apiClient.get<Export[]>(
        `/organizations/${orgId}/projects/${anyProjectId}/exports`
      );
      return res.data;
    },
    enabled: !!orgId && !!anyProjectId,
    refetchInterval: (query) => {
      const hasProcessing = query.state.data?.some((e) =>
        ["PENDING", "PROCESSING"].includes(e.status)
      );
      return hasProcessing ? 5000 : false;
    },
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<FormData>({
    resolver: zodResolver(schema),
    defaultValues: { format: "JSON" },
  });

  const createMutation = useMutation({
    mutationFn: async (data: FormData) => {
      // "format" é @RequestParam no backend, não parte do corpo da
      // requisição. A resposta também não usa o envelope ApiResponse.
      const res = await apiClient.post<Export>(
        `/organizations/${orgId}/projects/${data.projectId}/exports`,
        null,
        { params: { format: data.format } }
      );
      return res.data;
    },
    onSuccess: () => {
      toast.success("Exportação iniciada");
      qc.invalidateQueries({ queryKey: ["exports", orgId] });
      setOpen(false);
      reset();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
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
          <h2 className="text-xl font-bold text-[var(--color-text)]">Exportações</h2>
          <p className="text-sm text-[var(--color-text-muted)]">
            Exporte dados de projetos em CSV, JSON ou PDF.
          </p>
        </div>
        <Dialog open={open} onOpenChange={setOpen}>
          <DialogTrigger asChild>
            <Button size="sm" className="relative">
              <Plus className="size-4" /> Nova exportação
            </Button>
          </DialogTrigger>
          <DialogContent title="Nova exportação" description="Selecione o projeto e o formato desejado.">
            <form onSubmit={handleSubmit((d) => createMutation.mutateAsync(d))} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="export-project" required>Projeto</Label>
                <select
                  id="export-project"
                  {...register("projectId")}
                  className="flex h-10 w-full rounded-lg border border-[var(--color-border)] bg-[var(--color-surface-raised)] px-3 py-2 text-sm text-[var(--color-text)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)]"
                >
                  <option value="">Selecionar...</option>
                  {projects?.map((p) => (
                    <option key={p.id} value={p.id}>{p.name}</option>
                  ))}
                </select>
                {errors.projectId && (
                  <p className="text-xs text-red-500">{errors.projectId.message}</p>
                )}
              </div>
              <div className="space-y-1.5">
                <Label>Formato</Label>
                <div className="flex gap-2">
                  {(["JSON", "CSV", "PDF"] as ExportFormat[]).map((fmt) => {
                    const locked = isFreePlan && fmt !== "JSON";
                    return (
                      <label key={fmt} className={locked ? "flex-1 cursor-not-allowed" : "flex-1"}>
                        <input
                          type="radio"
                          value={fmt}
                          disabled={locked}
                          {...register("format")}
                          className="sr-only peer"
                        />
                        <div
                          className={`flex items-center justify-center gap-1.5 rounded-lg border px-3 py-2.5 text-sm font-medium transition-colors ${
                            locked
                              ? "border-[var(--color-border)] text-[var(--color-text-muted)] opacity-50"
                              : "border-[var(--color-border)] cursor-pointer peer-checked:border-[var(--color-accent)] peer-checked:text-[var(--color-accent)] peer-checked:bg-[var(--color-accent)]/5 hover:bg-[var(--color-surface-raised)]"
                          }`}
                        >
                          {locked ? <Lock className="size-3.5" /> : <FileText className="size-3.5" />}
                          {fmt}
                        </div>
                      </label>
                    );
                  })}
                </div>
                {isFreePlan && (
                  <p className="text-xs text-[var(--color-text-muted)]">
                    CSV e PDF são recursos Pro.{" "}
                    <Link href="/dashboard/billing" className="text-[var(--color-accent)] hover:underline">
                      Ver planos
                    </Link>
                  </p>
                )}
              </div>
              <div className="flex gap-2 justify-end pt-2">
                <Button type="button" variant="ghost" onClick={() => setOpen(false)}>Cancelar</Button>
                <Button type="submit" loading={isSubmitting}>Exportar</Button>
              </div>
            </form>
          </DialogContent>
        </Dialog>
      </div>

      {!exports?.length ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <Download className="size-10 text-[var(--color-text-muted)] mb-4" />
          <h3 className="text-base font-semibold text-[var(--color-text)]">Nenhuma exportação</h3>
          <p className="mt-1 text-sm text-[var(--color-text-muted)]">Exporte dados de um projeto para começar.</p>
          <Button className="mt-6" size="sm" onClick={() => setOpen(true)}>
            <Plus className="size-4" /> Nova exportação
          </Button>
        </div>
      ) : (
        <Card elevated>
          <ul className="divide-y divide-[var(--color-border)]">
            {exports.map((exp) => {
              const meta = statusMeta[exp.status];
              const isProcessing = ["PENDING", "PROCESSING"].includes(exp.status);
              return (
                <li key={exp.id} className="flex items-center gap-4 px-5 py-4">
                  <div className={`size-9 rounded-xl flex items-center justify-center shrink-0 ${
                    exp.status === "DONE"
                      ? "bg-emerald-50 text-emerald-600 dark:bg-emerald-950 dark:text-emerald-400"
                      : "bg-[var(--color-surface-raised)] text-[var(--color-text-muted)]"
                  }`}>
                    {isProcessing ? (
                      <RefreshCw className="size-4 animate-spin" />
                    ) : (
                      <FileText className="size-4" />
                    )}
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center gap-2 mb-0.5">
                      <p className="text-sm font-medium text-[var(--color-text)]">
                        Exportação {exp.format}
                      </p>
                      <Badge variant={meta.variant}>{meta.label}</Badge>
                    </div>
                    <p className="text-xs text-[var(--color-text-muted)]">
                      Solicitado em {formatDateTime(exp.createdAt)}
                      {exp.completedAt && ` · Concluído em ${formatDateTime(exp.completedAt)}`}
                    </p>
                  </div>
                  {exp.status === "DONE" && (
                    <a
                      href={`/api/organizations/${orgId}/projects/${exp.projectId}/exports/${exp.id}/download`}
                      download
                      className="shrink-0 p-2 rounded-lg text-[var(--color-accent)] hover:bg-[var(--color-accent)]/10 transition-colors"
                      aria-label="Baixar exportação"
                    >
                      <Download className="size-4" />
                    </a>
                  )}
                </li>
              );
            })}
          </ul>
        </Card>
      )}
    </div>
  );
}
