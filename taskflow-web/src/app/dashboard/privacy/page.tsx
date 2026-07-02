"use client";

import { useState } from "react";
import { Topbar } from "@/components/layout/Topbar";
import { apiClient } from "@/lib/api/axios";
import { Shield, Download, Trash2, AlertTriangle, CheckCircle } from "lucide-react";
import { toast } from "sonner";

export default function PrivacyPage() {
  const [exportLoading, setExportLoading] = useState(false);
  const [deleteLoading, setDeleteLoading] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [confirmText, setConfirmText] = useState("");

  async function handleExport() {
    setExportLoading(true);
    try {
      const { data } = await apiClient.get("/users/me/data-export");
      const blob = new Blob([JSON.stringify(data.data, null, 2)], {
        type: "application/json",
      });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `taskflow-dados-pessoais-${new Date().toISOString().split("T")[0]}.json`;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
      toast.success("Dados exportados com sucesso");
    } catch {
      toast.error("Erro ao exportar dados pessoais");
    } finally {
      setExportLoading(false);
    }
  }

  async function handleDeleteAccount() {
    if (confirmText !== "EXCLUIR CONTA") return;
    setDeleteLoading(true);
    try {
      await apiClient.delete("/users/me");
      toast.success("Conta anonimizada. Você será desconectado.");
      setTimeout(() => {
        window.location.href = "/auth/login";
      }, 2000);
    } catch {
      toast.error("Erro ao excluir conta");
      setDeleteLoading(false);
    }
  }

  return (
    <>
      <Topbar title="Privacidade e LGPD" />
      <main className="flex-1 overflow-y-auto p-6">
        <div className="max-w-2xl mx-auto space-y-6">

          {/* Header */}
          <div className="relative flex items-center gap-3 overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
            <div
              className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
              style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
              aria-hidden="true"
            />
            <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
            <div className="relative size-10 rounded-xl bg-blue-100 dark:bg-blue-950 flex items-center justify-center shrink-0">
              <Shield className="size-5 text-blue-600 dark:text-blue-400" />
            </div>
            <div className="relative">
              <h1 className="text-lg font-semibold text-[var(--color-text)]">
                Seus Direitos de Privacidade
              </h1>
              <p className="text-sm text-[var(--color-text-muted)]">
                Conforme a Lei Geral de Proteção de Dados (LGPD — Art. 18)
              </p>
            </div>
          </div>

          {/* Exportação de dados */}
          <div className="rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)] p-6 space-y-4">
            <div className="flex items-start gap-3">
              <div className="size-9 rounded-lg bg-emerald-100 dark:bg-emerald-950 flex items-center justify-center shrink-0">
                <Download className="size-4 text-emerald-600 dark:text-emerald-400" />
              </div>
              <div className="flex-1">
                <h2 className="font-medium text-[var(--color-text)]">
                  Exportar Meus Dados
                </h2>
                <p className="text-sm text-[var(--color-text-muted)] mt-1">
                  Baixe um arquivo JSON com todos os seus dados pessoais armazenados no TaskFlow Pro,
                  incluindo perfil e organizações das quais você faz parte.
                </p>
              </div>
            </div>

            <div className="flex items-center gap-2 text-xs text-[var(--color-text-muted)] bg-[var(--color-surface-raised)] rounded-lg px-3 py-2">
              <CheckCircle className="size-3.5 text-emerald-500 shrink-0" />
              Formato JSON legível por máquina — compatível com a maioria das ferramentas de análise
            </div>

            <button
              onClick={handleExport}
              disabled={exportLoading}
              className="flex items-center gap-2 px-4 py-2 rounded-lg bg-[var(--color-accent)] text-white text-sm font-medium hover:opacity-90 transition-opacity disabled:opacity-50"
            >
              <Download className="size-4" />
              {exportLoading ? "Exportando…" : "Baixar Meus Dados"}
            </button>
          </div>

          {/* Exclusão de conta */}
          <div className="rounded-xl border border-red-200 dark:border-red-900 bg-red-50 dark:bg-red-950/30 p-6 space-y-4">
            <div className="flex items-start gap-3">
              <div className="size-9 rounded-lg bg-red-100 dark:bg-red-900 flex items-center justify-center shrink-0">
                <Trash2 className="size-4 text-red-600 dark:text-red-400" />
              </div>
              <div className="flex-1">
                <h2 className="font-medium text-red-700 dark:text-red-400">
                  Direito ao Esquecimento
                </h2>
                <p className="text-sm text-red-600/80 dark:text-red-400/80 mt-1">
                  Solicite a anonimização permanente de todos os seus dados pessoais.
                  Esta ação é irreversível — seu e-mail, nome e dados de acesso serão removidos.
                </p>
              </div>
            </div>

            <div className="flex items-start gap-2 text-xs text-red-700 dark:text-red-400 bg-red-100 dark:bg-red-900/50 rounded-lg px-3 py-2">
              <AlertTriangle className="size-3.5 shrink-0 mt-0.5" />
              <span>
                Após a anonimização, seu acesso à plataforma será encerrado.
                Projetos e tarefas criados por você permanecerão, mas sem vínculo com sua identidade.
              </span>
            </div>

            {!showDeleteConfirm ? (
              <button
                onClick={() => setShowDeleteConfirm(true)}
                className="flex items-center gap-2 px-4 py-2 rounded-lg border border-red-300 dark:border-red-800 text-red-600 dark:text-red-400 text-sm font-medium hover:bg-red-100 dark:hover:bg-red-900/50 transition-colors"
              >
                <Trash2 className="size-4" />
                Solicitar Exclusão de Conta
              </button>
            ) : (
              <div className="space-y-3">
                <p className="text-sm font-medium text-red-700 dark:text-red-400">
                  Digite <strong>EXCLUIR CONTA</strong> para confirmar:
                </p>
                <input
                  type="text"
                  value={confirmText}
                  onChange={(e) => setConfirmText(e.target.value)}
                  placeholder="EXCLUIR CONTA"
                  className="w-full px-3 py-2 rounded-lg border border-red-300 dark:border-red-700 bg-white dark:bg-red-950 text-sm text-[var(--color-text)] placeholder-red-300 dark:placeholder-red-700 focus:outline-none focus:ring-2 focus:ring-red-500"
                />
                <div className="flex gap-2">
                  <button
                    onClick={handleDeleteAccount}
                    disabled={confirmText !== "EXCLUIR CONTA" || deleteLoading}
                    className="flex items-center gap-2 px-4 py-2 rounded-lg bg-red-600 text-white text-sm font-medium hover:bg-red-700 transition-colors disabled:opacity-40"
                  >
                    <Trash2 className="size-4" />
                    {deleteLoading ? "Processando…" : "Confirmar Exclusão"}
                  </button>
                  <button
                    onClick={() => {
                      setShowDeleteConfirm(false);
                      setConfirmText("");
                    }}
                    className="px-4 py-2 rounded-lg border border-[var(--color-border)] text-sm text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] transition-colors"
                  >
                    Cancelar
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Rodapé informativo */}
          <p className="text-xs text-[var(--color-text-muted)] text-center">
            Para dúvidas sobre seus dados, entre em contato:{" "}
            <a
              href="mailto:privacidade@taskflowpro.com"
              className="text-[var(--color-accent)] hover:underline"
            >
              privacidade@taskflowpro.com
            </a>
          </p>
        </div>
      </main>
    </>
  );
}
