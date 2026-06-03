"use client";

import { useEffect, useState } from "react";
import { useOrgStore } from "@/store/org";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Key, Plus, Trash2, Copy, Loader2, AlertCircle, Check } from "lucide-react";
import { toast } from "sonner";

interface ApiKey {
  id: string;
  name: string;
  prefix: string;
  scopes: string[];
  createdAt: string;
  expiresAt: string | null;
  lastUsedAt: string | null;
}

export default function ApiKeysPage() {
  const { currentOrg } = useOrgStore();
  const [keys, setKeys] = useState<ApiKey[]>([]);
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [newKey, setNewKey] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);

  const [form, setForm] = useState({
    name: "",
    scopes: [] as string[],
    expiresAt: "",
  });

  const SCOPES = [
    { value: "read", label: "Leitura — GET em todos os recursos" },
    { value: "write", label: "Escrita — POST/PUT/PATCH" },
    { value: "admin", label: "Admin — gerenciar membros e configurações" },
  ];

  useEffect(() => {
    if (!currentOrg) return;
    apiClient.get("/api-keys")
      .then((r) => setKeys(r.data.data ?? []))
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [currentOrg]);

  async function handleCreate() {
    if (!form.name.trim() || form.scopes.length === 0) {
      toast.error("Nome e ao menos um escopo são obrigatórios.");
      return;
    }
    setCreating(true);
    try {
      const res = await apiClient.post("/api-keys", {
        name: form.name,
        scopes: form.scopes,
        expiresAt: form.expiresAt || null,
      });
      const created: ApiKey = res.data.data;
      const rawKey: string = res.data.data.key ?? res.data.key;
      setKeys((prev) => [created, ...prev]);
      setNewKey(rawKey);
      setForm({ name: "", scopes: [], expiresAt: "" });
      setShowForm(false);
    } catch {
      toast.error("Erro ao criar API key.");
    } finally {
      setCreating(false);
    }
  }

  async function handleRevoke(id: string) {
    if (!confirm("Revogar esta API key? Ação irreversível.")) return;
    try {
      await apiClient.delete(`/api-keys/${id}`);
      setKeys((prev) => prev.filter((k) => k.id !== id));
      toast.success("API key revogada.");
    } catch {
      toast.error("Erro ao revogar key.");
    }
  }

  function toggleScope(scope: string) {
    setForm((prev) => ({
      ...prev,
      scopes: prev.scopes.includes(scope)
        ? prev.scopes.filter((s) => s !== scope)
        : [...prev.scopes, scope],
    }));
  }

  async function copyKey() {
    if (!newKey) return;
    await navigator.clipboard.writeText(newKey);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  return (
    <>
      <Topbar title="API Keys" />
      <main className="flex-1 overflow-y-auto p-6">
        <div className="max-w-3xl mx-auto space-y-6">

          {/* Alert: chave gerada */}
          {newKey && (
            <div className="bg-amber-50 border border-amber-200 rounded-xl p-4 space-y-3">
              <div className="flex items-start gap-3">
                <AlertCircle size={18} className="text-amber-600 shrink-0 mt-0.5" />
                <div>
                  <p className="text-sm font-semibold text-amber-800">Copie sua chave agora — ela não será exibida novamente!</p>
                  <p className="text-xs text-amber-600 mt-0.5">Guarde em local seguro. Esta chave oferece acesso à sua organização.</p>
                </div>
              </div>
              <div className="flex items-center gap-2 bg-white border border-amber-200 rounded-lg px-3 py-2">
                <code className="flex-1 text-xs font-mono text-slate-800 break-all">{newKey}</code>
                <button
                  onClick={copyKey}
                  className="shrink-0 p-1.5 rounded hover:bg-amber-100 text-amber-700 transition-colors"
                  aria-label="Copiar chave"
                >
                  {copied ? <Check size={14} /> : <Copy size={14} />}
                </button>
              </div>
              <button
                onClick={() => setNewKey(null)}
                className="text-xs text-amber-600 underline"
              >
                Já copiei, fechar
              </button>
            </div>
          )}

          {/* Header */}
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Key size={18} className="text-slate-500" />
              <h2 className="text-base font-semibold text-slate-900">Chaves de API</h2>
            </div>
            <button
              onClick={() => setShowForm(true)}
              className="flex items-center gap-2 px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors"
            >
              <Plus size={14} />
              Nova API Key
            </button>
          </div>

          {/* Formulário nova key */}
          {showForm && (
            <div className="bg-white rounded-xl border border-slate-200 p-5 space-y-4">
              <h3 className="text-sm font-semibold text-slate-900">Nova API Key</h3>
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Nome</label>
                <input
                  type="text"
                  placeholder="ex: CI/CD Pipeline, Integração Jira"
                  value={form.name}
                  onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div className="space-y-2">
                <label className="text-sm font-medium text-slate-700">Escopos</label>
                {SCOPES.map((scope) => (
                  <label key={scope.value} className="flex items-center gap-3 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={form.scopes.includes(scope.value)}
                      onChange={() => toggleScope(scope.value)}
                      className="rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                    />
                    <span className="text-sm text-slate-700">
                      <span className="font-medium">{scope.value}</span>
                      <span className="text-slate-400 ml-1">— {scope.label.split(" — ")[1]}</span>
                    </span>
                  </label>
                ))}
              </div>
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Expira em (opcional)</label>
                <input
                  type="date"
                  value={form.expiresAt}
                  onChange={(e) => setForm((p) => ({ ...p, expiresAt: e.target.value }))}
                  min={new Date().toISOString().split("T")[0]}
                  className="px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>
              <div className="flex items-center gap-3 pt-1">
                <button
                  onClick={handleCreate}
                  disabled={creating}
                  className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-60"
                >
                  {creating && <Loader2 size={14} className="animate-spin" />}
                  Criar chave
                </button>
                <button
                  onClick={() => setShowForm(false)}
                  className="text-sm text-slate-500 hover:text-slate-700"
                >
                  Cancelar
                </button>
              </div>
            </div>
          )}

          {/* Tabela de keys */}
          <div className="bg-white rounded-xl border border-slate-200 overflow-hidden">
            {loading ? (
              <div className="flex items-center justify-center p-12">
                <Loader2 className="animate-spin text-slate-400" size={24} />
              </div>
            ) : keys.length === 0 ? (
              <div className="p-12 text-center">
                <Key size={32} className="text-slate-300 mx-auto mb-3" />
                <p className="text-sm text-slate-400">Nenhuma API key criada.</p>
                <p className="text-xs text-slate-400 mt-1">Crie uma key para integrar o TaskFlow Pro com outras ferramentas.</p>
              </div>
            ) : (
              <table className="w-full text-sm">
                <thead>
                  <tr className="bg-slate-50 border-b border-slate-100">
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Nome</th>
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Prefix</th>
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Escopos</th>
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Criada</th>
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Expira</th>
                    <th className="text-left text-xs font-medium text-slate-500 px-4 py-3">Último uso</th>
                    <th className="px-4 py-3" />
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {keys.map((k) => (
                    <tr key={k.id} className="hover:bg-slate-50 transition-colors">
                      <td className="px-4 py-3 font-medium text-slate-900">{k.name}</td>
                      <td className="px-4 py-3">
                        <code className="text-xs font-mono text-slate-600 bg-slate-100 px-1.5 py-0.5 rounded">
                          {k.prefix}…
                        </code>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap gap-1">
                          {k.scopes.map((s) => (
                            <span key={s} className="text-xs bg-indigo-50 text-indigo-700 px-1.5 py-0.5 rounded font-medium">
                              {s}
                            </span>
                          ))}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-slate-500 text-xs">
                        {new Date(k.createdAt).toLocaleDateString("pt-BR")}
                      </td>
                      <td className="px-4 py-3 text-slate-500 text-xs">
                        {k.expiresAt ? new Date(k.expiresAt).toLocaleDateString("pt-BR") : "—"}
                      </td>
                      <td className="px-4 py-3 text-slate-500 text-xs">
                        {k.lastUsedAt ? new Date(k.lastUsedAt).toLocaleDateString("pt-BR") : "Nunca"}
                      </td>
                      <td className="px-4 py-3">
                        <button
                          onClick={() => handleRevoke(k.id)}
                          className="p-1.5 rounded hover:bg-red-50 text-slate-400 hover:text-red-600 transition-colors"
                          aria-label="Revogar chave"
                        >
                          <Trash2 size={14} />
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>

          <p className="text-xs text-slate-400">
            API keys concedem acesso programático ao TaskFlow Pro. Revogue imediatamente qualquer chave comprometida.
          </p>
        </div>
      </main>
    </>
  );
}
