"use client";

import { useState } from "react";

interface MfaSetupData {
  secret: string;
  qrCodeUri: string;
  backupCodes: string[];
}

export default function SecuritySettingsPage() {
  const [mfaSetupData, setMfaSetupData] = useState<MfaSetupData | null>(null);
  const [code, setCode] = useState("");
  const [backupCodes, setBackupCodes] = useState<string[]>([]);
  const [mfaEnabled, setMfaEnabled] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function startSetup() {
    setLoading(true);
    setError("");
    try {
      const res = await fetch("/api/auth/mfa/setup", {
        method: "POST",
        credentials: "include",
      });
      const data = await res.json() as { data?: MfaSetupData };
      if (data.data) setMfaSetupData(data.data);
    } catch {
      setError("Erro ao iniciar configuração MFA");
    } finally {
      setLoading(false);
    }
  }

  async function enableMfa() {
    if (!code || code.length !== 6) {
      setError("Código inválido — deve ter 6 dígitos");
      return;
    }
    setLoading(true);
    setError("");
    try {
      const res = await fetch("/api/auth/mfa/enable", {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code: parseInt(code, 10) }),
      });
      if (res.ok) {
        const data = await res.json() as { data?: { backupCodes?: string[] } };
        setBackupCodes(data.data?.backupCodes ?? []);
        setMfaEnabled(true);
        setMfaSetupData(null);
        setCode("");
      } else {
        setError("Código inválido. Tente novamente.");
      }
    } catch {
      setError("Erro ao ativar MFA");
    } finally {
      setLoading(false);
    }
  }

  async function disableMfa() {
    const confirmCode = prompt("Digite seu código TOTP para desativar o MFA:");
    if (!confirmCode) return;
    const res = await fetch("/api/auth/mfa/disable", {
      method: "POST",
      credentials: "include",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ code: parseInt(confirmCode, 10) }),
    });
    if (res.ok) {
      setMfaEnabled(false);
      setBackupCodes([]);
    } else {
      alert("Código inválido");
    }
  }

  return (
    <div className="max-w-2xl mx-auto py-8 px-4 space-y-8">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Segurança</h1>
        <p className="text-slate-500 mt-1">Gerencie autenticação de dois fatores e sessões ativas.</p>
      </div>

      <div className="border border-slate-200 rounded-2xl p-6">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="font-semibold text-slate-900">Autenticação de dois fatores (MFA)</h2>
            <p className="text-sm text-slate-500 mt-0.5">
              Use um app como Google Authenticator ou Authy para gerar códigos temporários.
            </p>
          </div>
          <span className={`px-3 py-1 rounded-full text-xs font-medium ${
            mfaEnabled ? "bg-green-100 text-green-700" : "bg-slate-100 text-slate-500"
          }`}>
            {mfaEnabled ? "Ativo" : "Inativo"}
          </span>
        </div>

        {error && <p className="text-sm text-red-600 mb-4">{error}</p>}

        {!mfaEnabled && !mfaSetupData && (
          <button
            onClick={startSetup}
            disabled={loading}
            className="px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg text-sm font-medium disabled:opacity-50"
          >
            {loading ? "Carregando..." : "Configurar MFA"}
          </button>
        )}

        {mfaSetupData && (
          <div className="space-y-4">
            <p className="text-sm text-slate-600">
              1. Escaneie o QR code com seu app de autenticação:
            </p>
            <div className="w-48 h-48 border border-slate-200 rounded-xl p-2 flex items-center justify-center bg-white">
              {/* eslint-disable-next-line @next/next/no-img-element */}
              <img
                src={`https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(mfaSetupData.qrCodeUri)}`}
                alt="QR Code para autenticação MFA"
                width={180}
                height={180}
              />
            </div>
            <p className="text-sm text-slate-500">
              Ou insira manualmente:{" "}
              <code className="bg-slate-100 px-2 py-0.5 rounded text-xs">{mfaSetupData.secret}</code>
            </p>
            <p className="text-sm text-slate-600">2. Digite o código de 6 dígitos gerado pelo app:</p>
            <div className="flex gap-3">
              <input
                type="text"
                inputMode="numeric"
                maxLength={6}
                placeholder="000000"
                value={code}
                onChange={e => setCode(e.target.value.replace(/\D/g, ""))}
                className="w-32 px-3 py-2 border border-slate-300 rounded-lg text-center text-lg tracking-widest"
              />
              <button
                onClick={enableMfa}
                disabled={loading || code.length !== 6}
                className="px-4 py-2 bg-green-600 hover:bg-green-700 text-white rounded-lg text-sm font-medium disabled:opacity-50"
              >
                Ativar MFA
              </button>
              <button
                onClick={() => { setMfaSetupData(null); setCode(""); setError(""); }}
                className="px-4 py-2 border border-slate-300 rounded-lg text-sm text-slate-600"
              >
                Cancelar
              </button>
            </div>
          </div>
        )}

        {mfaEnabled && backupCodes.length > 0 && (
          <div className="mt-4 p-4 bg-amber-50 border border-amber-200 rounded-xl">
            <p className="text-sm font-medium text-amber-800 mb-2">
              Guarde estes códigos de backup em local seguro — cada um só pode ser usado uma vez:
            </p>
            <div className="grid grid-cols-2 gap-2">
              {backupCodes.map((c, i) => (
                <code key={i} className="text-xs bg-white border border-amber-200 rounded px-2 py-1 text-center font-mono">
                  {c}
                </code>
              ))}
            </div>
          </div>
        )}

        {mfaEnabled && (
          <button
            onClick={disableMfa}
            className="mt-4 px-4 py-2 border border-red-300 text-red-600 hover:bg-red-50 rounded-lg text-sm font-medium"
          >
            Desativar MFA
          </button>
        )}
      </div>
    </div>
  );
}
