"use client";

import { useState, useEffect } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useOrgStore } from "@/store/org";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Check, Zap, Building2, Loader2, ExternalLink, AlertCircle, Clock, FileText } from "lucide-react";
import { PLANS } from "@/lib/plans";
import { toast } from "sonner";
import { trackEvent } from "@/lib/analytics";
import { getErrorMessage } from "@/lib/utils";

interface Subscription {
  plan: "FREE" | "PRO" | "BUSINESS";
  planDisplayName: string;
  status: "ACTIVE" | "TRIALING" | "PAST_DUE" | "CANCELED" | "INCOMPLETE";
  maxMembers: number;
  maxProjects: number;
  maxStorageBytes: number;
  currentPeriodEnd: string | null;
  trialEndsAt: string | null;
}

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
      window.location.href = res.data.data.checkoutUrl;
    } catch (err) {
      toast.error(getErrorMessage(err) || "Não foi possível iniciar o checkout.");
      setUpgrading(null);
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
            <div className="flex items-center gap-3 p-4 bg-emerald-50 border border-emerald-200 rounded-xl text-emerald-700">
              <Check size={18} />
              <span className="text-sm font-medium">{successMsg}</span>
            </div>
          )}

          {isTrialing && (
            <div className="flex items-center justify-between gap-3 p-4 bg-indigo-50 border border-indigo-200 rounded-xl text-indigo-700">
              <div className="flex items-center gap-3">
                <Clock size={18} />
                <div className="text-sm">
                  <span className="font-medium">
                    {trialDaysLeft > 0
                      ? `Seu trial termina em ${trialDaysLeft} dia${trialDaysLeft !== 1 ? "s" : ""}.`
                      : "Seu trial termina hoje."}
                  </span>
                  {" "}Adicione um cartão para continuar usando sem interrupções.
                </div>
              </div>
              <button
                onClick={handlePortal}
                disabled={upgrading === "portal"}
                className="shrink-0 flex items-center gap-1.5 text-sm font-semibold bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition-colors"
              >
                {upgrading === "portal" ? <Loader2 size={14} className="animate-spin" /> : null}
                Adicionar cartão
              </button>
            </div>
          )}

          {isPastDue && (
            <div className="flex items-center gap-3 p-4 bg-red-50 border border-red-200 rounded-xl text-red-700">
              <AlertCircle size={18} />
              <div className="text-sm">
                <span className="font-medium">Pagamento pendente — sua conta está bloqueada.</span>
                {" "}
                <button onClick={handlePortal} className="underline font-medium">
                  Atualizar forma de pagamento
                </button>
              </div>
            </div>
          )}

          {/* Plano atual */}
          {!loading && subscription && (
            <div className="bg-white rounded-2xl border border-slate-200 p-6">
              <h2 className="text-base font-semibold text-slate-900 mb-4">Plano atual</h2>
              <div className="flex items-center justify-between">
                <div>
                  <div className="flex items-center gap-2 mb-1">
                    <p className="text-2xl font-bold text-slate-900">{subscription.planDisplayName}</p>
                    {subscription.status === "TRIALING" && (
                      <span className="text-xs bg-indigo-100 text-indigo-700 px-2 py-0.5 rounded-full font-medium">
                        Trial
                      </span>
                    )}
                    {subscription.status === "PAST_DUE" && (
                      <span className="text-xs bg-red-100 text-red-700 px-2 py-0.5 rounded-full font-medium">
                        Pagamento pendente
                      </span>
                    )}
                    {subscription.status === "ACTIVE" && (
                      <span className="text-xs bg-emerald-100 text-emerald-700 px-2 py-0.5 rounded-full font-medium">
                        Ativo
                      </span>
                    )}
                  </div>
                  <p className="text-sm text-slate-500">
                    {subscription.maxMembers === -1 ? "Membros ilimitados" : `Até ${subscription.maxMembers} membros`}
                    {" · "}{subscription.maxProjects === -1 ? "Projetos ilimitados" : `${subscription.maxProjects} projetos`}
                    {" · "}{formatBytes(subscription.maxStorageBytes)} de storage
                  </p>
                  {subscription.currentPeriodEnd && (
                    <p className="text-xs text-slate-400 mt-1">
                      Renova em {new Date(subscription.currentPeriodEnd).toLocaleDateString("pt-BR")}
                    </p>
                  )}
                </div>
                {currentPlan !== "FREE" && (
                  <button onClick={handlePortal} disabled={upgrading === "portal"}
                    className="flex items-center gap-2 text-sm text-indigo-600 hover:text-indigo-700 font-medium px-4 py-2 rounded-lg border border-indigo-200 hover:bg-indigo-50 transition-colors">
                    {upgrading === "portal" ? <Loader2 size={14} className="animate-spin" /> : <ExternalLink size={14} />}
                    Gerenciar assinatura
                  </button>
                )}
              </div>
            </div>
          )}

          {/* Dados fiscais */}
          <div className="bg-white rounded-2xl border border-slate-200 p-6">
            <div className="flex items-center gap-2 mb-5">
              <FileText size={18} className="text-slate-500" />
              <h2 className="text-base font-semibold text-slate-900">Dados fiscais para faturamento</h2>
            </div>
            <form onSubmit={handleSubmit(onTaxSubmit)} className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">CPF / CNPJ</label>
                <input
                  type="text"
                  placeholder="00.000.000/0001-00"
                  maxLength={18}
                  {...register("cpfCnpj")}
                  onChange={(e) => {
                    const formatted = formatCpfCnpj(e.target.value);
                    setValue("cpfCnpj", formatted);
                  }}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                {errors.cpfCnpj && <p className="text-xs text-red-500">{errors.cpfCnpj.message}</p>}
              </div>
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Razão Social / Nome</label>
                <input
                  type="text"
                  placeholder="Empresa Ltda"
                  {...register("razaoSocial")}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                {errors.razaoSocial && <p className="text-xs text-red-500">{errors.razaoSocial.message}</p>}
              </div>
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">E-mail de cobrança</label>
                <input
                  type="email"
                  placeholder="financeiro@empresa.com"
                  {...register("emailCobranca")}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                {errors.emailCobranca && <p className="text-xs text-red-500">{errors.emailCobranca.message}</p>}
              </div>
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Endereço</label>
                <input
                  type="text"
                  placeholder="Rua Exemplo, 100 — São Paulo/SP"
                  {...register("endereco")}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                {errors.endereco && <p className="text-xs text-red-500">{errors.endereco.message}</p>}
              </div>
              <div className="md:col-span-2 flex justify-end">
                <button
                  type="submit"
                  disabled={taxSaving}
                  className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-60"
                >
                  {taxSaving && <Loader2 size={14} className="animate-spin" />}
                  Salvar dados fiscais
                </button>
              </div>
            </form>
          </div>

          {/* Cards de plano */}
          <div>
            <h2 className="text-base font-semibold text-slate-900 mb-4">Escolha seu plano</h2>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {PLANS.map((plan) => {
                const isCurrent = currentPlan === plan.id;
                const Icon = plan.id !== "FREE" ? (plan.id === "PRO" ? Zap : Building2) : null;
                return (
                  <div key={plan.id} className={`
                    relative bg-white rounded-2xl border-2 p-6 transition-all
                    ${isCurrent ? "border-indigo-500 shadow-md" : "border-slate-200 hover:border-slate-300"}
                  `}>
                    {"badge" in plan && plan.badge && (
                      <span className="absolute -top-3 left-1/2 -translate-x-1/2 text-xs font-semibold bg-indigo-600 text-white px-3 py-1 rounded-full">
                        {plan.badge}
                      </span>
                    )}
                    <div className="flex items-center gap-2 mb-4">
                      {Icon && <Icon size={18} className={plan.id === "PRO" ? "text-indigo-600" : "text-purple-600"} />}
                      <span className="font-semibold text-slate-900">{plan.name}</span>
                      {isCurrent && (
                        <span className="ml-auto text-xs bg-indigo-100 text-indigo-700 px-2 py-0.5 rounded-full font-medium">
                          Atual
                        </span>
                      )}
                    </div>
                    <div className="mb-5">
                      <span className="text-3xl font-bold text-slate-900">{plan.price}</span>
                      <span className="text-slate-400 text-sm ml-1">{plan.period}</span>
                    </div>
                    <ul className="space-y-2 mb-6">
                      {plan.features.map((f) => (
                        <li key={f} className="flex items-center gap-2 text-sm text-slate-600">
                          <Check size={14} className="text-indigo-600 shrink-0" />
                          {f}
                        </li>
                      ))}
                    </ul>
                    {plan.id === "FREE" ? (
                      <button disabled className="w-full py-2.5 rounded-lg bg-slate-100 text-slate-400 text-sm font-medium cursor-not-allowed">
                        {isCurrent ? "Plano atual" : "Downgrade"}
                      </button>
                    ) : (
                      <button
                        onClick={() => handleUpgrade(plan.id as "PRO" | "BUSINESS")}
                        disabled={isCurrent || upgrading === plan.id}
                        className={`
                          w-full flex items-center justify-center gap-2 py-2.5 rounded-lg text-sm font-medium transition-colors
                          ${isCurrent ? "bg-slate-100 text-slate-400 cursor-not-allowed" : "bg-indigo-600 hover:bg-indigo-700 text-white"}
                        `}>
                        {upgrading === plan.id && <Loader2 size={14} className="animate-spin" />}
                        {isCurrent ? "Plano atual" : `Fazer upgrade para ${plan.name}`}
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      </main>
    </>
  );
}
