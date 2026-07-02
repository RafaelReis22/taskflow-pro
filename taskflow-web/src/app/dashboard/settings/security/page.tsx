"use client";

import { useState } from "react";
import { Topbar } from "@/components/layout/Topbar";
import { ShieldCheck } from "lucide-react";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Badge } from "@/components/ui/badge";
import { Dialog, DialogContent } from "@/components/ui/dialog";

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

  const [disableOpen, setDisableOpen] = useState(false);
  const [disableCode, setDisableCode] = useState("");
  const [disableError, setDisableError] = useState("");
  const [disableLoading, setDisableLoading] = useState(false);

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
    if (!disableCode || disableCode.length !== 6) {
      setDisableError("Código inválido — deve ter 6 dígitos");
      return;
    }
    setDisableLoading(true);
    setDisableError("");
    try {
      const res = await fetch("/api/auth/mfa/disable", {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code: parseInt(disableCode, 10) }),
      });
      if (res.ok) {
        setMfaEnabled(false);
        setBackupCodes([]);
        setDisableOpen(false);
        setDisableCode("");
      } else {
        setDisableError("Código inválido. Tente novamente.");
      }
    } finally {
      setDisableLoading(false);
    }
  }

  return (
    <>
      <Topbar title="Segurança" />
      <main className="flex-1 overflow-y-auto p-6">
        <div className="max-w-2xl mx-auto space-y-6">
          <div className="relative overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
            <div
              className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
              style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
              aria-hidden="true"
            />
            <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
            <h1 className="relative text-xl font-bold text-[var(--color-text)]">Segurança</h1>
            <p className="relative text-sm text-[var(--color-text-muted)] mt-1">
              Gerencie autenticação de dois fatores e sessões ativas.
            </p>
          </div>

          <Card elevated>
            <CardContent className="p-6">
              <div className="flex items-center justify-between mb-4">
                <div className="flex items-center gap-2">
                  <ShieldCheck className="size-4 text-[var(--color-text-muted)]" aria-hidden="true" />
                  <div>
                    <h2 className="font-semibold text-[var(--color-text)]">Autenticação de dois fatores (MFA)</h2>
                    <p className="text-sm text-[var(--color-text-muted)] mt-0.5">
                      Use um app como Google Authenticator ou Authy para gerar códigos temporários.
                    </p>
                  </div>
                </div>
                <Badge variant={mfaEnabled ? "success" : "muted"}>
                  {mfaEnabled ? "Ativo" : "Inativo"}
                </Badge>
              </div>

              {error && <p className="text-sm text-red-600 dark:text-red-400 mb-4">{error}</p>}

              {!mfaEnabled && !mfaSetupData && (
                <Button onClick={startSetup} loading={loading}>
                  Configurar MFA
                </Button>
              )}

              {mfaSetupData && (
                <div className="space-y-4">
                  <p className="text-sm text-[var(--color-text-muted)]">
                    1. Escaneie o QR code com seu app de autenticação:
                  </p>
                  <div className="w-48 h-48 border border-[var(--color-border)] rounded-xl p-2 flex items-center justify-center bg-white">
                    {/* eslint-disable-next-line @next/next/no-img-element */}
                    <img
                      src={`https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(mfaSetupData.qrCodeUri)}`}
                      alt="QR Code para autenticação MFA"
                      width={180}
                      height={180}
                    />
                  </div>
                  <p className="text-sm text-[var(--color-text-muted)]">
                    Ou insira manualmente:{" "}
                    <code className="bg-[var(--color-surface-raised)] px-2 py-0.5 rounded text-xs">{mfaSetupData.secret}</code>
                  </p>
                  <p className="text-sm text-[var(--color-text-muted)]">2. Digite o código de 6 dígitos gerado pelo app:</p>
                  <div className="flex gap-3">
                    <Input
                      type="text"
                      inputMode="numeric"
                      maxLength={6}
                      placeholder="000000"
                      value={code}
                      onChange={e => setCode(e.target.value.replace(/\D/g, ""))}
                      className="w-32 text-center text-lg tracking-widest"
                    />
                    <Button onClick={enableMfa} disabled={code.length !== 6} loading={loading}>
                      Ativar MFA
                    </Button>
                    <Button
                      variant="secondary"
                      onClick={() => { setMfaSetupData(null); setCode(""); setError(""); }}
                    >
                      Cancelar
                    </Button>
                  </div>
                </div>
              )}

              {mfaEnabled && backupCodes.length > 0 && (
                <div className="mt-4 p-4 bg-amber-50 dark:bg-amber-500/10 border border-amber-200 dark:border-amber-500/30 rounded-xl">
                  <p className="text-sm font-medium text-amber-800 dark:text-amber-300 mb-2">
                    Guarde estes códigos de backup em local seguro — cada um só pode ser usado uma vez:
                  </p>
                  <div className="grid grid-cols-2 gap-2">
                    {backupCodes.map((c, i) => (
                      <code key={i} className="text-xs bg-[var(--color-surface)] border border-amber-200 dark:border-amber-500/30 rounded px-2 py-1 text-center font-mono text-[var(--color-text)]">
                        {c}
                      </code>
                    ))}
                  </div>
                </div>
              )}

              {mfaEnabled && (
                <Button
                  variant="outline"
                  onClick={() => setDisableOpen(true)}
                  className="mt-4 border-red-300 dark:border-red-500/40 text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-500/10 hover:text-red-600 dark:hover:text-red-400"
                >
                  Desativar MFA
                </Button>
              )}
            </CardContent>
          </Card>
        </div>
      </main>

      <Dialog open={disableOpen} onOpenChange={(open) => { setDisableOpen(open); if (!open) { setDisableCode(""); setDisableError(""); } }}>
        <DialogContent
          className="max-w-sm"
          title="Desativar MFA"
          description="Digite o código de 6 dígitos do seu app de autenticação para confirmar."
        >
          <div className="space-y-4">
            <div className="space-y-1.5">
              <Label htmlFor="disable-mfa-code">Código TOTP</Label>
              <Input
                id="disable-mfa-code"
                type="text"
                inputMode="numeric"
                maxLength={6}
                placeholder="000000"
                value={disableCode}
                onChange={(e) => setDisableCode(e.target.value.replace(/\D/g, ""))}
                error={disableError}
                className="text-center text-lg tracking-widest"
                autoFocus
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button variant="ghost" onClick={() => setDisableOpen(false)} disabled={disableLoading}>
                Cancelar
              </Button>
              <Button variant="destructive" onClick={disableMfa} disabled={disableCode.length !== 6} loading={disableLoading}>
                Desativar
              </Button>
            </div>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}
