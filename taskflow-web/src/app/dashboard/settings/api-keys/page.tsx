"use client";

import { useEffect, useState } from "react";
import { useOrgStore } from "@/store/org";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Key, Plus, Trash2, Copy, Loader2, AlertCircle, Check } from "lucide-react";
import { toast } from "sonner";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";

interface ApiKey {
  id: string;
  name: string;
  keyPrefix: string;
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
  const [revokeTarget, setRevokeTarget] = useState<ApiKey | null>(null);
  const [revoking, setRevoking] = useState(false);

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

  // Endpoint real é escopado por organização (/organizations/{orgId}/api-keys)
  // — a versão anterior chamava /api-keys direto, que não existe (a rota
  // raiz caía no handler de arquivo estático do Spring, virando 500). Criar
  // também usa query params, não JSON body (@RequestParam no controller),
  // e "expiresInDays" em vez de uma data — convertido a partir do campo de
  // data do formulário.
  useEffect(() => {
    if (!currentOrg) return;
    apiClient.get(`/organizations/${currentOrg.id}/api-keys`)
      .then((r) => setKeys(r.data.data ?? []))
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [currentOrg]);

  async function handleCreate() {
    if (!currentOrg) return;
    if (!form.name.trim() || form.scopes.length === 0) {
      toast.error("Nome e ao menos um escopo são obrigatórios.");
      return;
    }
    setCreating(true);
    try {
      const params = new URLSearchParams();
      params.set("name", form.name);
      form.scopes.forEach((s) => params.append("scopes", s));
      if (form.expiresAt) {
        const days = Math.max(
          1,
          Math.ceil((new Date(form.expiresAt).getTime() - Date.now()) / (1000 * 60 * 60 * 24))
        );
        params.set("expiresInDays", String(days));
      }
      const res = await apiClient.post(
        `/organizations/${currentOrg.id}/api-keys?${params.toString()}`
      );
      const created: ApiKey = res.data.data;
      const rawKey: string = res.data.data.key;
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

  async function handleRevoke() {
    if (!revokeTarget || !currentOrg) return;
    setRevoking(true);
    try {
      await apiClient.delete(`/organizations/${currentOrg.id}/api-keys/${revokeTarget.id}`);
      setKeys((prev) => prev.filter((k) => k.id !== revokeTarget.id));
      toast.success("API key revogada.");
    } catch {
      toast.error("Erro ao revogar key.");
    } finally {
      setRevoking(false);
      setRevokeTarget(null);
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

          {/* Header */}
          <div className="relative overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
            <div
              className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
              style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
              aria-hidden="true"
            />
            <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
            <h2 className="relative text-xl font-bold text-[var(--color-text)]">API Keys</h2>
            <p className="relative text-sm text-[var(--color-text-muted)]">
              Acesso programático ao TaskFlow Pro. Revogue imediatamente qualquer chave comprometida.
            </p>
          </div>

          {/* Alert: chave gerada */}
          {newKey && (
            <div className="bg-amber-50 dark:bg-amber-500/10 border border-amber-200 dark:border-amber-500/30 rounded-xl p-4 space-y-3">
              <div className="flex items-start gap-3">
                <AlertCircle size={18} className="text-amber-600 dark:text-amber-400 shrink-0 mt-0.5" />
                <div>
                  <p className="text-sm font-semibold text-amber-800 dark:text-amber-300">Copie sua chave agora — ela não será exibida novamente!</p>
                  <p className="text-xs text-amber-600 dark:text-amber-400 mt-0.5">Guarde em local seguro. Esta chave oferece acesso à sua organização.</p>
                </div>
              </div>
              <div className="flex items-center gap-2 bg-[var(--color-surface)] border border-amber-200 dark:border-amber-500/30 rounded-lg px-3 py-2">
                <code className="flex-1 text-xs font-mono text-[var(--color-text)] break-all">{newKey}</code>
                <button
                  onClick={copyKey}
                  className="shrink-0 p-1.5 rounded hover:bg-amber-100 dark:hover:bg-amber-500/15 text-amber-700 dark:text-amber-400 transition-colors"
                  aria-label="Copiar chave"
                >
                  {copied ? <Check size={14} /> : <Copy size={14} />}
                </button>
              </div>
              <button
                onClick={() => setNewKey(null)}
                className="text-xs text-amber-600 dark:text-amber-400 underline"
              >
                Já copiei, fechar
              </button>
            </div>
          )}

          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Key size={18} className="text-[var(--color-text-muted)]" />
              <h3 className="text-base font-semibold text-[var(--color-text)]">Chaves de API</h3>
            </div>
            <Button size="sm" onClick={() => setShowForm(true)}>
              <Plus size={14} />
              Nova API Key
            </Button>
          </div>

          {/* Formulário nova key */}
          {showForm && (
            <Card elevated>
              <CardContent className="p-5 space-y-4">
                <h3 className="text-sm font-semibold text-[var(--color-text)]">Nova API Key</h3>
                <div className="space-y-1.5">
                  <Label htmlFor="apikey-name">Nome</Label>
                  <Input
                    id="apikey-name"
                    type="text"
                    placeholder="ex: CI/CD Pipeline, Integração Jira"
                    value={form.name}
                    onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))}
                  />
                </div>
                <div className="space-y-2">
                  <Label>Escopos</Label>
                  {SCOPES.map((scope) => (
                    <label key={scope.value} className="flex items-center gap-3 cursor-pointer">
                      <input
                        type="checkbox"
                        checked={form.scopes.includes(scope.value)}
                        onChange={() => toggleScope(scope.value)}
                        className="rounded border-[var(--color-border)] text-[var(--color-accent)] focus:ring-[var(--color-accent)]"
                      />
                      <span className="text-sm text-[var(--color-text)]">
                        <span className="font-medium">{scope.value}</span>
                        <span className="text-[var(--color-text-muted)] ml-1">— {scope.label.split(" — ")[1]}</span>
                      </span>
                    </label>
                  ))}
                </div>
                <div className="space-y-1.5">
                  <Label htmlFor="apikey-expires">Expira em (opcional)</Label>
                  <Input
                    id="apikey-expires"
                    type="date"
                    value={form.expiresAt}
                    onChange={(e) => setForm((p) => ({ ...p, expiresAt: e.target.value }))}
                    min={new Date().toISOString().split("T")[0]}
                    className="w-auto"
                  />
                </div>
                <div className="flex items-center gap-3 pt-1">
                  <Button onClick={handleCreate} loading={creating}>
                    Criar chave
                  </Button>
                  <Button variant="ghost" onClick={() => setShowForm(false)}>
                    Cancelar
                  </Button>
                </div>
              </CardContent>
            </Card>
          )}

          {/* Tabela de keys */}
          <Card elevated className="overflow-hidden">
            {loading ? (
              <div className="flex items-center justify-center p-12">
                <Loader2 className="animate-spin text-[var(--color-text-muted)]" size={24} />
              </div>
            ) : keys.length === 0 ? (
              <div className="p-12 text-center">
                <Key size={32} className="text-[var(--color-text-muted)] opacity-50 mx-auto mb-3" />
                <p className="text-sm text-[var(--color-text-muted)]">Nenhuma API key criada.</p>
                <p className="text-xs text-[var(--color-text-muted)] mt-1">Crie uma key para integrar o TaskFlow Pro com outras ferramentas.</p>
              </div>
            ) : (
              <table className="w-full text-sm">
                <thead>
                  <tr className="bg-[var(--color-surface-raised)] border-b border-[var(--color-border)]">
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Nome</th>
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Prefix</th>
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Escopos</th>
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Criada</th>
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Expira</th>
                    <th className="text-left text-xs font-medium text-[var(--color-text-muted)] px-4 py-3">Último uso</th>
                    <th className="px-4 py-3" />
                  </tr>
                </thead>
                <tbody className="divide-y divide-[var(--color-border)]">
                  {keys.map((k) => (
                    <tr key={k.id} className="hover:bg-[var(--color-surface-raised)] transition-colors">
                      <td className="px-4 py-3 font-medium text-[var(--color-text)]">{k.name}</td>
                      <td className="px-4 py-3">
                        <code className="text-xs font-mono text-[var(--color-text-muted)] bg-[var(--color-surface-raised)] px-1.5 py-0.5 rounded">
                          {k.keyPrefix}…
                        </code>
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex flex-wrap gap-1">
                          {k.scopes.map((s) => (
                            <span key={s} className="text-xs bg-[var(--color-accent)]/10 text-[var(--color-accent)] px-1.5 py-0.5 rounded font-medium">
                              {s}
                            </span>
                          ))}
                        </div>
                      </td>
                      <td className="px-4 py-3 text-[var(--color-text-muted)] text-xs">
                        {new Date(k.createdAt).toLocaleDateString("pt-BR")}
                      </td>
                      <td className="px-4 py-3 text-[var(--color-text-muted)] text-xs">
                        {k.expiresAt ? new Date(k.expiresAt).toLocaleDateString("pt-BR") : "—"}
                      </td>
                      <td className="px-4 py-3 text-[var(--color-text-muted)] text-xs">
                        {k.lastUsedAt ? new Date(k.lastUsedAt).toLocaleDateString("pt-BR") : "Nunca"}
                      </td>
                      <td className="px-4 py-3">
                        <button
                          onClick={() => setRevokeTarget(k)}
                          className="p-1.5 rounded hover:bg-red-50 dark:hover:bg-red-500/10 text-[var(--color-text-muted)] hover:text-red-600 dark:hover:text-red-400 transition-colors"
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
          </Card>
        </div>
      </main>

      <ConfirmDialog
        open={!!revokeTarget}
        onOpenChange={(open) => !open && setRevokeTarget(null)}
        title="Revogar API key?"
        description={`A chave "${revokeTarget?.name}" deixará de funcionar imediatamente. Essa ação não pode ser desfeita.`}
        confirmLabel="Revogar"
        variant="destructive"
        loading={revoking}
        onConfirm={handleRevoke}
      />
    </>
  );
}
