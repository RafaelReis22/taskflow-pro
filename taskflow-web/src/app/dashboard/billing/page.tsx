"use client";

import { useState, useEffect } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useOrgStore } from "@/store/org";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Check, Zap, Building2, ExternalLink, AlertCircle, Clock, FileText } from "lucide-react";
import { PLANS } from "@/lib/plans";
import { toast } from "sonner";
import { trackEvent } from "@/lib/analytics";
import { getErrorMessage } from "@/lib/utils";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";

interface Subscription {
  plan: "FREE" | "PRO" | "BUSINESS";
  planDisplayName: string;
  status: "ACTIVE" | "TRIALING" | "PAST_DUE" | "CANCELED" | "INCOMPLETE";
  maxMembers: number;
  maxProjects: number;
  maxStorageBytes: number;
  currentPeriodEnd: string | null;
  trialEndsAt: string | null;
  cancelScheduledAt: string | null;
}

const PLAN_RANK: Record<string, number> = { FREE: 0, PRO: 1, BUSINESS: 2 };

function daysUntil(dateStr: string): number {
  const diff = new Date(dateStr).getTime() - Date.now();
  return Math.max(0, Math.ceil(diff / (1000 * 60 * 60 * 24)));
}

function formatBytes(bytes: number) {
  if (bytes >= 1024 * 1024 * 1024) return `${Math.round(bytes / (1024 * 1024 * 1024))} GB`;
  return `${Math.round(bytes / (1024 * 1024))} MB`;
}

function formatCpfCnpj(value: string): string {
  const digits = value.replace(/\D/g, "");
  if (digits.length <= 11) {
    return digits
      .replace(/(\d{3})(\d)/, "$1.$2")
      .replace(/(\d{3})(\d)/, "$1.$2")
      .replace(/(\d{3})(\d{1,2})$/, "$1-$2");
  }
  return digits
    .replace(/^(\d{2})(\d)/, "$1.$2")
    .replace(/^(\d{2})\.(\d{3})(\d)/, "$1.$2.$3")
    .replace(/\.(\d{3})(\d)/, ".$1/$2")
    .replace(/(\d{4})(\d)/, "$1-$2");
}

const taxSchema = z.object({
  cpfCnpj: z.string().min(11, "CPF ou CNPJ obrigatório").refine((v) => {
    const d = v.replace(/\D/g, "");
    return d.length === 11 || d.length === 14;
  }, "CPF (11 dígitos) ou CNPJ (14 dígitos)"),
  razaoSocial: z.string().min(2, "Razão social obrigatória"),
  emailCobranca: z.string().email("E-mail inválido"),
  endereco: z.string().min(5, "Endereço obrigatório"),
});

type TaxFormData = z.infer<typeof taxSchema>;

export default function BillingPage() {
  const { currentOrg } = useOrgStore();
  const [subscription, setSubscription] = useState<Subscription | null>(null);
  const [loading, setLoading] = useState(true);
  const [upgrading, setUpgrading] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [taxSaving, setTaxSaving] = useState(false);
  const [confirmDowngradeOpen, setConfirmDowngradeOpen] = useState(false);

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm<TaxFormData>({ resolver: zodResolver(taxSchema) });

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("success")) {
      setSuccessMsg("Assinatura ativada com sucesso!");
      trackEvent("CheckoutCompleted");
    }
    if (params.get("canceled")) setSuccessMsg(null);
  }, []);

  useEffect(() => {
    if (!currentOrg) return;
    apiClient.get(`/billing/subscription/${currentOrg.id}`)
      .then((r) => setSubscription(r.data.data))
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [currentOrg]);

  async function handleUpgrade(planId: "PRO" | "BUSINESS") {
    if (!currentOrg) return;
    setUpgrading(planId);
    try {
      const res = await apiClient.post(`/billing/checkout/${currentOrg.id}?plano=${planId}`);
      trackEvent("CheckoutStarted", { plan: planId });
      const checkoutUrl = res.data.data.checkoutUrl;
      if (checkoutUrl) {
        // Assinatura nova (vindo do Gratuito) — precisa passar pelo Checkout
        // hospedado do Stripe pra coletar forma de pagamento.
        window.location.href = checkoutUrl;
        return;
      }
      // Sem checkoutUrl: já tinha assinatura paga e trocou de plano direto
      // via API (upgrade OU downgrade entre Pro/Business), sem precisar de
      // checkout novo nem redirecionar a página.
      toast.success(`Plano alterado para ${planId === "PRO" ? "Pro" : "Business"}!`);
      const updated = await apiClient.get(`/billing/subscription/${currentOrg.id}`);
      setSubscription(updated.data.data);
      setUpgrading(null);
    } catch (err) {
      toast.error(getErrorMessage(err) || "Não foi possível trocar de plano.");
      setUpgrading(null);
    }
  }

  async function handleDowngradeToFree() {
    if (!currentOrg) return;
    setUpgrading("FREE");
    try {
      const res = await apiClient.post(`/billing/cancel/${currentOrg.id}`);
      setSubscription(res.data.data);
      toast.success("Cancelamento agendado — você fica no plano atual até o fim do período pago.");
    } catch (err) {
      toast.error(getErrorMessage(err) || "Não foi possível cancelar a assinatura.");
    } finally {
      setUpgrading(null);
      setConfirmDowngradeOpen(false);
    }
  }

  async function handlePortal() {
    if (!currentOrg) return;
    setUpgrading("portal");
    try {
      const res = await apiClient.post(`/billing/portal/${currentOrg.id}`);
      window.location.href = res.data.data.url ?? res.data.data.checkoutUrl;
    } catch (err) {
      toast.error(getErrorMessage(err) || "Não foi possível abrir o portal de cobrança.");
      setUpgrading(null);
    }
  }

  async function onTaxSubmit(data: TaxFormData) {
    if (!currentOrg) return;
    setTaxSaving(true);
    try {
      await apiClient.post(`/billing/tax-info/${currentOrg.id}`, {
        cpfCnpj: data.cpfCnpj.replace(/\D/g, ""),
        razaoSocial: data.razaoSocial,
        emailCobranca: data.emailCobranca,
        endereco: data.endereco,
      });
      toast.success("Dados fiscais salvos com sucesso!");
    } catch {
      toast.error("Erro ao salvar dados fiscais.");
    } finally {
      setTaxSaving(false);
    }
  }

  const currentPlan = subscription?.plan ?? "FREE";
  const isPastDue = subscription?.status === "PAST_DUE";
  const isTrialing = subscription?.status === "TRIALING";
  const trialDaysLeft = isTrialing && subscription?.trialEndsAt
    ? daysUntil(subscription.trialEndsAt)
    : 0;

  return (
    <>
      <Topbar title="Plano e Cobrança" />
      <main className="flex-1 overflow-y-auto p-6">
        <div className="max-w-4xl mx-auto space-y-8">
          {successMsg && (
            <div className="flex items-center gap-3 p-4 bg-emerald-50 dark:bg-emerald-500/10 border border-emerald-200 dark:border-emerald-500/30 rounded-xl text-emerald-700 dark:text-emerald-400">
              <Check size={18} />
              <span className="text-sm font-medium">{successMsg}</span>
            </div>
          )}

          {isTrialing && (
            <div className="flex items-center justify-between gap-3 p-4 bg-[var(--color-accent)]/10 border border-[var(--color-accent)]/30 rounded-xl text-[var(--color-accent)]">
              <div className="flex items-center gap-3">
                <Clock size={18} className="shrink-0" />
                <div className="text-sm text-[var(--color-text)]">
                  <span className="font-medium">
                    {trialDaysLeft > 0
                      ? `Seu trial termina em ${trialDaysLeft} dia${trialDaysLeft !== 1 ? "s" : ""}.`
                      : "Seu trial termina hoje."}
                  </span>
                  {" "}Adicione um cartão para continuar usando sem interrupções.
                </div>
              </div>
              <Button size="sm" onClick={handlePortal} loading={upgrading === "portal"} className="shrink-0">
                Adicionar cartão
              </Button>
            </div>
          )}

          {isPastDue && (
            <div className="flex items-center gap-3 p-4 bg-red-50 dark:bg-red-500/10 border border-red-200 dark:border-red-500/30 rounded-xl text-red-700 dark:text-red-400">
              <AlertCircle size={18} className="shrink-0" />
              <div className="text-sm">
                <span className="font-medium">Pagamento pendente — sua conta está bloqueada.</span>
                {" "}
                <button onClick={handlePortal} className="underline font-medium">
                  Atualizar forma de pagamento
                </button>
              </div>
            </div>
          )}

          {subscription?.cancelScheduledAt && (
            <div className="flex items-center gap-3 p-4 bg-amber-50 dark:bg-amber-500/10 border border-amber-200 dark:border-amber-500/30 rounded-xl text-amber-700 dark:text-amber-400">
              <Clock size={18} className="shrink-0" />
              <span className="text-sm font-medium">
                Cancelamento agendado — você fica no plano {subscription.planDisplayName} até{" "}
                {new Date(subscription.cancelScheduledAt).toLocaleDateString("pt-BR")}, depois volta pro Gratuito.
              </span>
            </div>
          )}

          {/* Plano atual — mesmo tratamento de profundidade (glow + grão) da
              tela inicial do dashboard, em vez de um card branco liso. */}
          {!loading && subscription && (
            <Card elevated className="relative overflow-hidden p-6">
              <div
                className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
                style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
                aria-hidden="true"
              />
              <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
              <div className="relative">
                <h2 className="text-base font-semibold text-[var(--color-text)] mb-4">Plano atual</h2>
                <div className="flex items-center justify-between flex-wrap gap-4">
                  <div>
                    <div className="flex items-center gap-2 mb-1">
                      <p className="text-2xl font-bold text-[var(--color-text)]">{subscription.planDisplayName}</p>
                      {subscription.status === "TRIALING" && (
                        <span className="text-xs bg-[var(--color-accent)]/10 text-[var(--color-accent)] px-2 py-0.5 rounded-full font-medium">
                          Trial
                        </span>
                      )}
                      {subscription.status === "PAST_DUE" && (
                        <span className="text-xs bg-red-100 dark:bg-red-500/15 text-red-700 dark:text-red-400 px-2 py-0.5 rounded-full font-medium">
                          Pagamento pendente
                        </span>
                      )}
                      {subscription.status === "ACTIVE" && (
                        <span className="text-xs bg-emerald-100 dark:bg-emerald-500/15 text-emerald-700 dark:text-emerald-400 px-2 py-0.5 rounded-full font-medium">
                          Ativo
                        </span>
                      )}
                    </div>
                    <p className="text-sm text-[var(--color-text-muted)]">
                      {subscription.maxMembers === -1 ? "Membros ilimitados" : `Até ${subscription.maxMembers} membros`}
                      {" · "}{subscription.maxProjects === -1 ? "Projetos ilimitados" : `${subscription.maxProjects} projetos`}
                      {" · "}{formatBytes(subscription.maxStorageBytes)} de storage
                    </p>
                    {subscription.currentPeriodEnd && (
                      <p className="text-xs text-[var(--color-text-muted)] mt-1">
                        Renova em {new Date(subscription.currentPeriodEnd).toLocaleDateString("pt-BR")}
                      </p>
                    )}
                  </div>
                  {currentPlan !== "FREE" && (
                    <Button variant="outline" size="sm" onClick={handlePortal} loading={upgrading === "portal"}>
                      {upgrading !== "portal" && <ExternalLink size={14} />}
                      Gerenciar assinatura
                    </Button>
                  )}
                </div>
              </div>
            </Card>
          )}

          {/* Dados fiscais */}
          <Card elevated>
            <CardContent className="p-6">
              <div className="flex items-center gap-2 mb-5">
                <FileText size={18} className="text-[var(--color-text-muted)]" />
                <h2 className="text-base font-semibold text-[var(--color-text)]">Dados fiscais para faturamento</h2>
              </div>
              <form onSubmit={handleSubmit(onTaxSubmit)} className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <Label htmlFor="cpfCnpj">CPF / CNPJ</Label>
                  <Input
                    id="cpfCnpj"
                    type="text"
                    placeholder="00.000.000/0001-00"
                    maxLength={18}
                    error={errors.cpfCnpj?.message}
                    {...register("cpfCnpj")}
                    onChange={(e) => {
                      const formatted = formatCpfCnpj(e.target.value);
                      setValue("cpfCnpj", formatted);
                    }}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="razaoSocial">Razão Social / Nome</Label>
                  <Input
                    id="razaoSocial"
                    type="text"
                    placeholder="Empresa Ltda"
                    error={errors.razaoSocial?.message}
                    {...register("razaoSocial")}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="emailCobranca">E-mail de cobrança</Label>
                  <Input
                    id="emailCobranca"
                    type="email"
                    placeholder="financeiro@empresa.com"
                    error={errors.emailCobranca?.message}
                    {...register("emailCobranca")}
                  />
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="endereco">Endereço</Label>
                  <Input
                    id="endereco"
                    type="text"
                    placeholder="Rua Exemplo, 100 — São Paulo/SP"
                    error={errors.endereco?.message}
                    {...register("endereco")}
                  />
                </div>
                <div className="md:col-span-2 flex justify-end">
                  <Button type="submit" loading={taxSaving}>
                    Salvar dados fiscais
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>

          {/* Cards de plano — o plano em destaque ganha a mesma borda em
              gradiente animado da landing page, em vez de só uma borda mais
              grossa colorida. */}
          <div>
            <h2 className="text-base font-semibold text-[var(--color-text)] mb-4">Escolha seu plano</h2>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {PLANS.map((plan) => {
                const isCurrent = currentPlan === plan.id;
                const Icon = plan.id !== "FREE" ? (plan.id === "PRO" ? Zap : Building2) : null;
                const highlight = "badge" in plan && !!plan.badge;
                return (
                  <div
                    key={plan.id}
                    className={highlight ? "rounded-2xl p-[1.5px] animate-gradient-text md:-mt-2" : ""}
                    style={
                      highlight
                        ? {
                            backgroundImage:
                              "linear-gradient(115deg, oklch(65% 0.19 265), oklch(68% 0.18 320), oklch(70% 0.16 200), oklch(65% 0.19 265))",
                            backgroundSize: "300% auto",
                          }
                        : undefined
                    }
                  >
                    <div
                      className={`relative h-full rounded-[calc(1rem-1.5px)] border p-6 transition-all ${
                        highlight
                          ? "border-transparent bg-[var(--color-surface)] shadow-lg"
                          : `rounded-2xl bg-[var(--color-surface)] ${isCurrent ? "border-[var(--color-accent)]" : "border-[var(--color-border)] hover:border-[var(--color-text-muted)]"}`
                      }`}
                    >
                      {highlight && (
                        <span className="absolute -top-3 left-1/2 -translate-x-1/2 text-xs font-semibold bg-[var(--color-accent)] text-white px-3 py-1 rounded-full shadow-md">
                          {plan.badge}
                        </span>
                      )}
                      <div className="flex items-center gap-2 mb-4">
                        {Icon && <Icon size={18} className={plan.id === "PRO" ? "text-[var(--color-accent)]" : "text-violet-600 dark:text-violet-400"} />}
                        <span className="font-semibold text-[var(--color-text)]">{plan.name}</span>
                        {isCurrent && (
                          <span className="ml-auto text-xs bg-[var(--color-accent)]/10 text-[var(--color-accent)] px-2 py-0.5 rounded-full font-medium">
                            Atual
                          </span>
                        )}
                      </div>
                      <div className="mb-5">
                        <span className="text-3xl font-bold text-[var(--color-text)]">{plan.price}</span>
                        <span className="text-[var(--color-text-muted)] text-sm ml-1">{plan.period}</span>
                      </div>
                      <ul className="space-y-2 mb-6">
                        {plan.features.map((f) => (
                          <li key={f} className="flex items-center gap-2 text-sm text-[var(--color-text-muted)]">
                            <Check size={14} className="text-[var(--color-accent)] shrink-0" />
                            {f}
                          </li>
                        ))}
                      </ul>
                      {plan.id === "FREE" ? (
                        <Button
                          onClick={() => setConfirmDowngradeOpen(true)}
                          disabled={isCurrent || !!subscription?.cancelScheduledAt}
                          loading={upgrading === "FREE"}
                          variant="secondary"
                          className="w-full"
                        >
                          {isCurrent
                            ? "Plano atual"
                            : subscription?.cancelScheduledAt
                              ? "Cancelamento agendado"
                              : "Fazer downgrade"}
                        </Button>
                      ) : (
                        <Button
                          onClick={() => handleUpgrade(plan.id as "PRO" | "BUSINESS")}
                          disabled={isCurrent}
                          loading={upgrading === plan.id}
                          variant={isCurrent ? "secondary" : "primary"}
                          className="w-full"
                        >
                          {isCurrent
                            ? "Plano atual"
                            : (PLAN_RANK[plan.id] ?? 0) < (PLAN_RANK[currentPlan] ?? 0)
                              ? `Fazer downgrade para ${plan.name}`
                              : `Fazer upgrade para ${plan.name}`}
                        </Button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      </main>

      <ConfirmDialog
        open={confirmDowngradeOpen}
        onOpenChange={setConfirmDowngradeOpen}
        title="Cancelar assinatura paga?"
        description="Isso agenda o cancelamento para o fim do período atual — você continua com acesso ao plano pago até lá, e depois volta pro Gratuito automaticamente."
        confirmLabel="Agendar cancelamento"
        variant="destructive"
        loading={upgrading === "FREE"}
        onConfirm={handleDowngradeToFree}
      />
    </>
  );
}
