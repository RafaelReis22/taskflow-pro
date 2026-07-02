"use client";

import { useEffect, useState } from "react";
import { useOrgStore } from "@/store/org";
import { useAuthStore } from "@/store/auth";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Shield, Loader2, Trash2 } from "lucide-react";
import { toast } from "sonner";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";

interface SsoConfig {
  id?: string;
  provider: "OIDC";
  issuerUrl: string;
  clientId: string;
  clientSecret: string;
  emailDomain: string;
  enabled: boolean;
}

export default function SsoPage() {
  const { currentOrg } = useOrgStore();
  const user = useAuthStore((s) => s.user);
  const [config, setConfig] = useState<Partial<SsoConfig>>({
    provider: "OIDC",
    issuerUrl: "",
    clientId: "",
    clientSecret: "",
    emailDomain: "",
    enabled: true,
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false);

  // user.role é o papel de sistema do Spring Security (ROLE_USER), sem
  // relação com o papel dentro da organização — nunca é "OWNER", então esse
  // gate ficava sempre travado em "Apenas o Owner...", mesmo pra quem é
  // owner de verdade. Organization.ownerId é a fonte correta (mesmo bug já
  // corrigido em MembersView.tsx, ali via lista de membros; aqui dá pra
  // comparar direto porque a organização já traz o ownerId).
  const isOwner = !!currentOrg && !!user && currentOrg.ownerId === user.id;

  useEffect(() => {
    if (!currentOrg || !isOwner) {
      setLoading(false);
      return;
    }
    apiClient.get(`/organizations/${currentOrg.id}/sso`)
      .then((r) => {
        // O backend nunca devolve clientSecret de volta (correto, é um
        // segredo) — sem isso, o campo virava undefined e o React acusava
        // "input controlado virando não controlado". String vazia mantém o
        // input controlado; o usuário precisa reinserir o secret pra
        // qualquer salvamento, o que é o comportamento esperado pra um
        // campo sensível que o servidor não expõe de volta.
        if (r.data.data) setConfig({ ...r.data.data, clientSecret: "" });
      })
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [currentOrg, isOwner]);

  async function handleSave() {
    if (!currentOrg) return;
    if (!config.issuerUrl || !config.clientId || !config.clientSecret || !config.emailDomain) {
      toast.error("Preencha todos os campos obrigatórios.");
      return;
    }
    setSaving(true);
    try {
      await apiClient.put(`/organizations/${currentOrg.id}/sso`, config);
      toast.success("Configuração SSO salva com sucesso!");
    } catch {
      toast.error("Erro ao salvar configuração SSO.");
    } finally {
      setSaving(false);
    }
  }

  async function handleDelete() {
    if (!currentOrg) return;
    setDeleting(true);
    try {
      await apiClient.delete(`/organizations/${currentOrg.id}/sso`);
      setConfig({ provider: "OIDC", issuerUrl: "", clientId: "", clientSecret: "", emailDomain: "", enabled: true });
      toast.success("Configuração SSO removida.");
    } catch {
      toast.error("Erro ao remover SSO.");
    } finally {
      setDeleting(false);
      setConfirmDeleteOpen(false);
    }
  }

  if (!isOwner) {
    return (
      <>
        <Topbar title="Single Sign-On (SSO)" />
        <main className="flex-1 overflow-y-auto p-6">
          <div className="max-w-2xl mx-auto">
            <div className="bg-amber-50 dark:bg-amber-500/10 border border-amber-200 dark:border-amber-500/30 rounded-xl p-6 text-center">
              <Shield size={32} className="text-amber-500 dark:text-amber-400 mx-auto mb-3" />
              <p className="text-sm font-semibold text-amber-800 dark:text-amber-300">Apenas o Owner da organização pode configurar SSO.</p>
            </div>
          </div>
        </main>
      </>
    );
  }

  return (
    <>
      <Topbar title="Single Sign-On (SSO)" />
      <main className="flex-1 overflow-y-auto p-6">
        <div className="max-w-2xl mx-auto space-y-6">
          <div className="relative flex items-center gap-3 overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
            <div
              className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
              style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
              aria-hidden="true"
            />
            <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
            <Shield size={18} className="relative text-[var(--color-text-muted)] shrink-0" />
            <div className="relative">
              <h2 className="text-base font-semibold text-[var(--color-text)]">Configuração OIDC/SSO</h2>
              <p className="text-xs text-[var(--color-text-muted)] mt-0.5">Permita que membros façam login com o provedor de identidade da sua empresa.</p>
            </div>
          </div>

          {loading ? (
            <div className="flex items-center justify-center p-12">
              <Loader2 className="animate-spin text-[var(--color-text-muted)]" size={24} />
            </div>
          ) : (
            <Card elevated>
              <CardContent className="p-6 space-y-5">
                {/* Enabled toggle */}
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-[var(--color-text)]">SSO ativo</p>
                    <p className="text-xs text-[var(--color-text-muted)] mt-0.5">Quando desativado, usuários continuam usando e-mail/senha.</p>
                  </div>
                  <button
                    role="switch"
                    aria-checked={config.enabled}
                    onClick={() => setConfig((p) => ({ ...p, enabled: !p.enabled }))}
                    className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                      config.enabled ? "bg-[var(--color-accent)]" : "bg-[var(--color-border)]"
                    }`}
                  >
                    <span
                      className={`inline-block h-4 w-4 transform rounded-full bg-white shadow transition-transform ${
                        config.enabled ? "translate-x-6" : "translate-x-1"
                      }`}
                    />
                  </button>
                </div>

                <hr className="border-[var(--color-border)]" />

                {/* Provider */}
                <div className="space-y-1.5">
                  <Label htmlFor="sso-provider">Tipo de provider</Label>
                  <select
                    id="sso-provider"
                    value={config.provider}
                    onChange={(e) => setConfig((p) => ({ ...p, provider: e.target.value as "OIDC" }))}
                    className="w-full h-10 px-3 border border-[var(--color-border)] rounded-lg text-sm focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-accent)] bg-[var(--color-surface-raised)] text-[var(--color-text)]"
                  >
                    <option value="OIDC">OIDC (OpenID Connect)</option>
                  </select>
                </div>

                {/* Issuer URL */}
                <div className="space-y-1.5">
                  <Label htmlFor="sso-issuer" required>Issuer URL</Label>
                  <Input
                    id="sso-issuer"
                    type="url"
                    value={config.issuerUrl}
                    onChange={(e) => setConfig((p) => ({ ...p, issuerUrl: e.target.value }))}
                    placeholder="https://accounts.google.com"
                  />
                  <p className="text-xs text-[var(--color-text-muted)]">Exemplos: Google Workspace, Okta, Azure AD (https://login.microsoftonline.com/&#123;tenantId&#125;/v2.0)</p>
                </div>

                {/* Client ID */}
                <div className="space-y-1.5">
                  <Label htmlFor="sso-client-id" required>Client ID</Label>
                  <Input
                    id="sso-client-id"
                    type="text"
                    value={config.clientId}
                    onChange={(e) => setConfig((p) => ({ ...p, clientId: e.target.value }))}
                    placeholder="1234567890-abc.apps.googleusercontent.com"
                  />
                </div>

                {/* Client Secret */}
                <div className="space-y-1.5">
                  <Label htmlFor="sso-client-secret" required>Client Secret</Label>
                  <Input
                    id="sso-client-secret"
                    type="password"
                    value={config.clientSecret}
                    onChange={(e) => setConfig((p) => ({ ...p, clientSecret: e.target.value }))}
                    placeholder="••••••••••••••••"
                  />
                </div>

                {/* Email Domain */}
                <div className="space-y-1.5">
                  <Label htmlFor="sso-domain" required>Domínio de e-mail</Label>
                  <Input
                    id="sso-domain"
                    type="text"
                    value={config.emailDomain}
                    onChange={(e) => setConfig((p) => ({ ...p, emailDomain: e.target.value }))}
                    placeholder="empresa.com.br"
                  />
                  <p className="text-xs text-[var(--color-text-muted)]">
                    Informativo por enquanto — o redirecionamento automático de login por domínio ainda não está disponível.
                  </p>
                </div>

                <div className="flex items-center justify-between pt-2">
                  {config.id && (
                    <Button
                      variant="ghost"
                      onClick={() => setConfirmDeleteOpen(true)}
                      disabled={deleting}
                      className="text-red-600 dark:text-red-400 hover:text-red-700 dark:hover:text-red-300"
                    >
                      <Trash2 size={14} />
                      Remover SSO
                    </Button>
                  )}
                  <div className="ml-auto">
                    <Button onClick={handleSave} loading={saving}>
                      Salvar configuração
                    </Button>
                  </div>
                </div>
              </CardContent>
            </Card>
          )}
        </div>
      </main>

      <ConfirmDialog
        open={confirmDeleteOpen}
        onOpenChange={setConfirmDeleteOpen}
        title="Remover configuração SSO?"
        description="Usuários que fazem login via SSO precisarão passar a usar e-mail/senha."
        confirmLabel="Remover"
        variant="destructive"
        loading={deleting}
        onConfirm={handleDelete}
      />
    </>
  );
}
