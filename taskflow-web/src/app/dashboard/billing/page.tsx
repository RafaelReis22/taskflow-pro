"use client";

import { useState, useEffect } from "react";
import { useOrgStore } from "@/store/org";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Check, Zap, Building2, Loader2, ExternalLink, AlertCircle, Clock } from "lucide-react";
import { PLANS } from "@/lib/plans";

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

const ICON_MAP = { PRO: Zap, BUSINESS: Building2 } as const;

function formatBytes(bytes: number) {
  if (bytes >= 1024 * 1024 * 1024) return `${Math.round(bytes / (1024 * 1024 * 1024))} GB`;
  return `${Math.round(bytes / (1024 * 1024))} MB`;
}

export default function BillingPage() {
  const { currentOrg } = useOrgStore();
  const [subscription, setSubscription] = useState<Subscription | null>(null);
  const [loading, setLoading] = useState(true);
  const [upgrading, setUpgrading] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    if (params.get("success")) setSuccessMsg("Assinatura ativada com sucesso!");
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
      window.location.href = res.data.data.checkoutUrl;
    } catch {
      setUpgrading(null);
    }
  }

  async function handlePortal() {
    if (!currentOrg) return;
    setUpgrading("portal");
    try {
      const res = await apiClient.post(`/billing/portal/${currentOrg.id}`);
      window.location.href = res.data.data.checkoutUrl;
    } catch {
      setUpgrading(null);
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
            <div className="flex items-center gap-3 p-4 bg-amber-50 border border-amber-200 rounded-xl text-amber-700">
              <AlertCircle size={18} />
              <div className="text-sm">
                <span className="font-medium">Pagamento pendente — </span>
                <button onClick={handlePortal} className="underline">atualizar forma de pagamento</button>
              </div>
            </div>
          )}

          {/* Plano atual */}
          {!loading && subscription && (
            <div className="bg-white rounded-2xl border border-slate-200 p-6">
              <h2 className="text-base font-semibold text-slate-900 mb-4">Plano atual</h2>
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-2xl font-bold text-slate-900">{subscription.planDisplayName}</p>
                  <p className="text-sm text-slate-500 mt-1">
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
                    className="flex items-center gap-2 text-sm text-indigo-600 hover:text-indigo-700 font-medium">
                    {upgrading === "portal" ? <Loader2 size={14} className="animate-spin" /> : <ExternalLink size={14} />}
                    Gerenciar cobrança
                  </button>
                )}
              </div>
            </div>
          )}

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
