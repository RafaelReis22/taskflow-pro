"use client";

import { useState, createContext, useContext } from "react";

type UpgradeReason = "projects" | "members" | "storage" | "feature" | "subscription";

interface UpgradeModalContextType {
  show: (reason: UpgradeReason) => void;
}

const UpgradeModalContext = createContext<UpgradeModalContextType>({ show: () => {} });

export function useUpgradeModal() {
  return useContext(UpgradeModalContext);
}

const REASON_MESSAGES: Record<UpgradeReason, { title: string; description: string }> = {
  projects: {
    title: "Limite de projetos atingido",
    description: "Você atingiu o limite de projetos do plano gratuito. Faça upgrade para criar projetos ilimitados.",
  },
  members: {
    title: "Limite de membros atingido",
    description: "Seu plano atual permite até 3 membros por organização. Faça upgrade para adicionar mais pessoas.",
  },
  storage: {
    title: "Armazenamento cheio",
    description: "Você atingiu o limite de armazenamento do seu plano. Faça upgrade para mais espaço.",
  },
  feature: {
    title: "Recurso exclusivo",
    description: "Este recurso está disponível apenas em planos pagos. Faça upgrade para desbloquear.",
  },
  subscription: {
    title: "Assinatura necessária",
    description: "Seu trial expirou ou há um problema com seu pagamento. Atualize sua assinatura para continuar.",
  },
};

export function UpgradeModalProvider({ children }: { children: React.ReactNode }) {
  const [reason, setReason] = useState<UpgradeReason | null>(null);

  const msg = reason ? REASON_MESSAGES[reason] : null;

  return (
    <UpgradeModalContext.Provider value={{ show: setReason }}>
      {children}
      {reason && msg && (
        <div className="fixed inset-0 bg-black/60 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full p-8">
            <div className="text-center mb-6">
              <div className="w-12 h-12 bg-indigo-100 rounded-full flex items-center justify-center mx-auto mb-4">
                <svg className="w-6 h-6 text-indigo-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                  <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M13 10V3L4 14h7v7l9-11h-7z" />
                </svg>
              </div>
              <h2 className="text-xl font-bold text-slate-900">{msg.title}</h2>
              <p className="text-slate-500 mt-2 text-sm">{msg.description}</p>
            </div>

            <div className="space-y-3 mb-6">
              <div className="border border-indigo-200 rounded-xl p-4 bg-indigo-50">
                <div className="flex justify-between items-center">
                  <div>
                    <p className="font-semibold text-slate-900">Pro</p>
                    <p className="text-xs text-slate-500">20 membros · 50 projetos · 5 GB</p>
                  </div>
                  <span className="text-indigo-600 font-bold">R$79/mês</span>
                </div>
              </div>
              <div className="border border-slate-200 rounded-xl p-4">
                <div className="flex justify-between items-center">
                  <div>
                    <p className="font-semibold text-slate-900">Business</p>
                    <p className="text-xs text-slate-500">Ilimitado · SSO · API Keys</p>
                  </div>
                  <span className="text-slate-700 font-bold">R$199/mês</span>
                </div>
              </div>
            </div>

            <div className="flex gap-3">
              <button
                onClick={() => setReason(null)}
                className="flex-1 py-2.5 border border-slate-300 rounded-xl text-sm text-slate-600 hover:bg-slate-50 transition-colors"
              >
                Agora não
              </button>
              <a
                href="/dashboard/billing"
                className="flex-1 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-sm font-medium text-center transition-colors"
              >
                Ver planos
              </a>
            </div>
          </div>
        </div>
      )}
    </UpgradeModalContext.Provider>
  );
}
