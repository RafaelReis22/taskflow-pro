"use client";

import { useEffect, useState } from "react";
import { useOrgStore } from "@/store/org";
import { useAuthStore } from "@/store/auth";
import { apiClient } from "@/lib/api/axios";
import { Topbar } from "@/components/layout/Topbar";
import { Shield, Loader2, Trash2 } from "lucide-react";
import { toast } from "sonner";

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

  const isOwner = user?.role === "OWNER";

  useEffect(() => {
    if (!currentOrg) return;
    apiClient.get(`/organizations/${currentOrg.id}/sso`)
      .then((r) => {
        if (r.data.data) setConfig(r.data.data);
      })
      .catch(() => null)
      .finally(() => setLoading(false));
  }, [currentOrg]);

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
    if (!currentOrg || !confirm("Remover configuração SSO? Usuários que fazem login via SSO precisarão usar e-mail/senha.")) return;
    setDeleting(true);
    try {
      await apiClient.delete(`/organizations/${currentOrg.id}/sso`);
      setConfig({ provider: "OIDC", issuerUrl: "", clientId: "", clientSecret: "", emailDomain: "", enabled: true });
      toast.success("Configuração SSO removida.");
    } catch {
      toast.error("Erro ao remover SSO.");
    } finally {
      setDeleting(false);
    }
  }

  if (!isOwner) {
    return (
      <>
        <Topbar title="Single Sign-On (SSO)" />
        <main className="flex-1 overflow-y-auto p-6">
          <div className="max-w-2xl mx-auto">
            <div className="bg-amber-50 border border-amber-200 rounded-xl p-6 text-center">
              <Shield size={32} className="text-amber-500 mx-auto mb-3" />
              <p className="text-sm font-semibold text-amber-800">Apenas o Owner da organização pode configurar SSO.</p>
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
          <div className="flex items-center gap-2">
            <Shield size={18} className="text-slate-500" />
            <div>
              <h2 className="text-base font-semibold text-slate-900">Configuração OIDC/SSO</h2>
              <p className="text-xs text-slate-500 mt-0.5">Permita que membros façam login com o provedor de identidade da sua empresa.</p>
            </div>
          </div>

          {loading ? (
            <div className="flex items-center justify-center p-12">
              <Loader2 className="animate-spin text-slate-400" size={24} />
            </div>
          ) : (
            <div className="bg-white rounded-xl border border-slate-200 p-6 space-y-5">
              {/* Enabled toggle */}
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-sm font-medium text-slate-900">SSO ativo</p>
                  <p className="text-xs text-slate-500 mt-0.5">Quando desativado, usuários continuam usando e-mail/senha.</p>
                </div>
                <button
                  role="switch"
                  aria-checked={config.enabled}
                  onClick={() => setConfig((p) => ({ ...p, enabled: !p.enabled }))}
                  className={`relative inline-flex h-6 w-11 items-center rounded-full transition-colors ${
                    config.enabled ? "bg-indigo-600" : "bg-slate-200"
                  }`}
                >
                  <span
                    className={`inline-block h-4 w-4 transform rounded-full bg-white shadow transition-transform ${
                      config.enabled ? "translate-x-6" : "translate-x-1"
                    }`}
                  />
                </button>
              </div>

              <hr className="border-slate-100" />

              {/* Provider */}
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Tipo de provider</label>
                <select
                  value={config.provider}
                  onChange={(e) => setConfig((p) => ({ ...p, provider: e.target.value as "OIDC" }))}
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500 bg-white"
                >
                  <option value="OIDC">OIDC (OpenID Connect)</option>
                </select>
              </div>

              {/* Issuer URL */}
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Issuer URL <span className="text-red-500">*</span></label>
                <input
                  type="url"
                  value={config.issuerUrl}
                  onChange={(e) => setConfig((p) => ({ ...p, issuerUrl: e.target.value }))}
                  placeholder="https://accounts.google.com"
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                <p className="text-xs text-slate-400">Exemplos: Google Workspace, Okta, Azure AD (https://login.microsoftonline.com/&#123;tenantId&#125;/v2.0)</p>
              </div>

              {/* Client ID */}
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Client ID <span className="text-red-500">*</span></label>
                <input
                  type="text"
                  value={config.clientId}
                  onChange={(e) => setConfig((p) => ({ ...p, clientId: e.target.value }))}
                  placeholder="1234567890-abc.apps.googleusercontent.com"
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>

              {/* Client Secret */}
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Client Secret <span className="text-red-500">*</span></label>
                <input
                  type="password"
                  value={config.clientSecret}
                  onChange={(e) => setConfig((p) => ({ ...p, clientSecret: e.target.value }))}
                  placeholder="••••••••••••••••"
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
              </div>

              {/* Email Domain */}
              <div className="space-y-1.5">
                <label className="text-sm font-medium text-slate-700">Domínio de e-mail <span className="text-red-500">*</span></label>
                <input
                  type="text"
                  value={config.emailDomain}
                  onChange={(e) => setConfig((p) => ({ ...p, emailDomain: e.target.value }))}
                  placeholder="empresa.com.br"
                  className="w-full px-3 py-2 border border-slate-200 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-indigo-500"
                />
                <p className="text-xs text-slate-400">Usuários com este domínio serão redirecionados para o SSO automaticamente.</p>
              </div>

              <div className="flex items-center justify-between pt-2">
                {config.id && (
                  <button
                    onClick={handleDelete}
                    disabled={deleting}
                    className="flex items-center gap-2 text-sm text-red-600 hover:text-red-700 font-medium"
                  >
                    {deleting ? <Loader2 size={14} className="animate-spin" /> : <Trash2 size={14} />}
                    Remover SSO
                  </button>
                )}
                <div className="ml-auto">
                  <button
                    onClick={handleSave}
                    disabled={saving}
                    className="flex items-center gap-2 px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-medium rounded-lg transition-colors disabled:opacity-60"
                  >
                    {saving && <Loader2 size={14} className="animate-spin" />}
                    Salvar configuração
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>
      </main>
    </>
  );
}
