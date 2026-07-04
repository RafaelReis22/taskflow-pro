"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { apiClient } from "@/lib/api/axios";
import { Loader2, Users, Building2, TrendingUp, Clock } from "lucide-react";

interface AdminMetrics {
  totalUsers: number;
  totalOrganizations: number;
  estimatedMrr: number;
  orgsOnTrial: number;
  planDistribution: {
    FREE: number;
    PRO: number;
    BUSINESS: number;
    PAST_DUE: number;
  };
}

interface OrgSummary {
  id: string;
  name: string;
  plan: string;
  status: string;
  memberCount: number;
  createdAt: string;
}

export default function AdminPage() {
  const router = useRouter();
  // useAuthStore sozinho nunca é hidratado nessa página fora do shell do
  // dashboard — só useCurrentUser() de fato busca /users/me/profile.
  const { user, isLoading: loadingUser } = useCurrentUser();
  const [metrics, setMetrics] = useState<AdminMetrics | null>(null);
  const [orgs, setOrgs] = useState<OrgSummary[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (loadingUser) return;
    if (!user) {
      router.replace("/dashboard");
      return;
    }
    if (user.role !== "SYSTEM_ADMIN") {
      router.replace("/dashboard");
      return;
    }

    Promise.all([
      apiClient.get("/admin/metrics"),
      apiClient.get("/admin/organizations"),
    ])
      .then(([metricsRes, orgsRes]) => {
        setMetrics(metricsRes.data.data);
        setOrgs(orgsRes.data.data ?? []);
      })
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [user, loadingUser, router]);

  if (loadingUser || !user || user.role !== "SYSTEM_ADMIN") {
    return null;
  }

  if (loading) {
    return (
      <div className="flex items-center justify-center min-h-screen">
        <Loader2 className="animate-spin text-indigo-600" size={32} />
      </div>
    );
  }

  const cards = [
    { label: "Total de Usuários", value: metrics?.totalUsers ?? 0, icon: Users, color: "text-indigo-600 bg-indigo-50" },
    { label: "Organizações", value: metrics?.totalOrganizations ?? 0, icon: Building2, color: "text-emerald-600 bg-emerald-50" },
    { label: "MRR Estimado", value: `R$ ${(metrics?.estimatedMrr ?? 0).toLocaleString("pt-BR", { minimumFractionDigits: 2 })}`, icon: TrendingUp, color: "text-purple-600 bg-purple-50" },
    { label: "Orgs em Trial", value: metrics?.orgsOnTrial ?? 0, icon: Clock, color: "text-amber-600 bg-amber-50" },
  ];

  const dist = metrics?.planDistribution;

  return (
    <div className="min-h-screen bg-slate-50 p-8">
      <div className="max-w-6xl mx-auto space-y-8">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Painel Admin</h1>
          <p className="text-sm text-slate-500 mt-1">Visão geral do sistema TaskFlow Pro</p>
        </div>

        {/* Metric cards */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {cards.map((card) => {
            const Icon = card.icon;
            return (
              <div key={card.label} className="bg-white rounded-xl border border-slate-200 p-5">
                <div className="flex items-center justify-between mb-3">
                  <p className="text-sm font-medium text-slate-600">{card.label}</p>
                  <div className={`p-2 rounded-lg ${card.color}`}>
                    <Icon size={16} />
                  </div>
                </div>
                <p className="text-2xl font-bold text-slate-900">{card.value}</p>
              </div>
            );
          })}
        </div>

        {/* Plan distribution */}
        {dist && (
          <div className="bg-white rounded-xl border border-slate-200 p-6">
            <h2 className="text-base font-semibold text-slate-900 mb-4">Distribuição de planos</h2>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              {(["FREE", "PRO", "BUSINESS", "PAST_DUE"] as const).map((plan) => {
                const count = dist[plan] ?? 0;
                const total = Object.values(dist).reduce((a, b) => a + b, 0) || 1;
                const pct = Math.round((count / total) * 100);
                const colors: Record<string, string> = {
                  FREE: "bg-slate-100 text-slate-600",
                  PRO: "bg-indigo-100 text-indigo-700",
                  BUSINESS: "bg-purple-100 text-purple-700",
                  PAST_DUE: "bg-red-100 text-red-700",
                };
                return (
                  <div key={plan} className={`rounded-lg p-4 ${colors[plan]}`}>
                    <p className="text-xs font-medium uppercase tracking-wide">{plan.replace("_", " ")}</p>
                    <p className="text-2xl font-bold mt-1">{count}</p>
                    <p className="text-xs mt-0.5 opacity-70">{pct}% do total</p>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* Organizations table */}
        <div className="bg-white rounded-xl border border-slate-200 overflow-hidden">
          <div className="p-6 border-b border-slate-100">
            <h2 className="text-base font-semibold text-slate-900">Organizações recentes</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-100">
                  <th className="text-left text-xs font-medium text-slate-500 px-6 py-3">Nome</th>
                  <th className="text-left text-xs font-medium text-slate-500 px-6 py-3">Plano</th>
                  <th className="text-left text-xs font-medium text-slate-500 px-6 py-3">Status</th>
                  <th className="text-left text-xs font-medium text-slate-500 px-6 py-3">Membros</th>
                  <th className="text-left text-xs font-medium text-slate-500 px-6 py-3">Criado em</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {orgs.map((org) => (
                  <tr key={org.id} className="hover:bg-slate-50 transition-colors">
                    <td className="px-6 py-3 font-medium text-slate-900">{org.name}</td>
                    <td className="px-6 py-3">
                      <span className="inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium bg-indigo-50 text-indigo-700">
                        {org.plan}
                      </span>
                    </td>
                    <td className="px-6 py-3">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${
                        org.status === "ACTIVE" ? "bg-emerald-50 text-emerald-700" :
                        org.status === "PAST_DUE" ? "bg-red-50 text-red-700" :
                        org.status === "TRIALING" ? "bg-amber-50 text-amber-700" :
                        "bg-slate-100 text-slate-600"
                      }`}>
                        {org.status}
                      </span>
                    </td>
                    <td className="px-6 py-3 text-slate-600">{org.memberCount}</td>
                    <td className="px-6 py-3 text-slate-500">
                      {new Date(org.createdAt).toLocaleDateString("pt-BR")}
                    </td>
                  </tr>
                ))}
                {orgs.length === 0 && (
                  <tr>
                    <td colSpan={5} className="px-6 py-8 text-center text-slate-400 text-sm">
                      Nenhuma organização encontrada.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
