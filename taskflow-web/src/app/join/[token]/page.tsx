"use client";

import { useEffect, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { apiClient } from "@/lib/api/axios";
import { getErrorMessage } from "@/lib/utils";
import { savePendingInvite, takePendingInvite } from "@/lib/pendingInvite";
import { Zap, Loader2, CheckCircle, XCircle } from "lucide-react";
import Link from "next/link";

type State = "loading" | "ready" | "accepting" | "success" | "error";

// Mesma forma de /invite/[token] (convite por e-mail), mas pro link
// geral e reutilizável da organização — aceita não é amarrado a
// nenhum e-mail específico, então não existe o caso "este convite
// pertence a outro e-mail" aqui.
export default function JoinPage() {
  const { token } = useParams<{ token: string }>();
  const router = useRouter();
  const { user, isLoading: isLoadingUser } = useCurrentUser({ silent: true });
  const [state, setState] = useState<State>("loading");
  const [errorMsg, setErrorMsg] = useState("");
  const [orgName, setOrgName] = useState("");

  useEffect(() => {
    if (!token) return;
    apiClient.get(`/join/preview?token=${token}`)
      .then((r) => {
        setOrgName(r.data.data?.organizationName ?? "");
        setState("ready");
      })
      .catch((err) => {
        setErrorMsg(getErrorMessage(err) || "Link inválido ou desativado.");
        setState("error");
      });
  }, [token]);

  // Salva assim que a página monta, sem esperar a checagem assíncrona
  // de "está logado?" terminar — se a pessoa clicar em "Entrar com
  // conta existente"/"Criar nova conta" antes dessa checagem resolver,
  // o token nunca era salvo e o retorno automático depois do login não
  // funcionava (bug real encontrado em teste manual).
  useEffect(() => {
    if (token) savePendingInvite("join", token);
  }, [token]);

  useEffect(() => {
    if (!isLoadingUser && user) takePendingInvite();
  }, [isLoadingUser, user]);

  async function handleAccept() {
    if (!user) {
      router.push(`/auth/login?callbackUrl=/join/${token}`);
      return;
    }
    setState("accepting");
    try {
      await apiClient.post(`/join/accept?token=${token}`);
      setState("success");
      setTimeout(() => router.push("/dashboard"), 2000);
    } catch (err: unknown) {
      setErrorMsg(getErrorMessage(err) || "Erro ao entrar na organização.");
      setState("error");
    }
  }

  return (
    <div className="min-h-screen bg-slate-950 flex items-center justify-center p-6">
      <div className="w-full max-w-md bg-slate-900 border border-slate-800 rounded-2xl p-8 text-center">
        <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-indigo-500 mx-auto mb-6">
          <Zap className="h-6 w-6 text-white" />
        </div>
        <h1 className="text-2xl font-bold text-white mb-2">TaskFlow Pro</h1>

        {state === "loading" && (
          <div className="flex items-center justify-center gap-2 mt-6 text-slate-400">
            <Loader2 className="h-5 w-5 animate-spin" />
            <span>Verificando link...</span>
          </div>
        )}

        {state === "error" && (
          <div className="mt-6">
            <div className="flex items-center justify-center gap-2 text-red-400 mb-4">
              <XCircle className="h-5 w-5" />
              <span className="text-sm">{errorMsg}</span>
            </div>
            <Link href="/" className="text-sm text-indigo-400 hover:text-indigo-300">
              Voltar para o início
            </Link>
          </div>
        )}

        {state === "success" && (
          <div className="mt-6">
            <div className="flex items-center justify-center gap-2 text-emerald-400 mb-4">
              <CheckCircle className="h-5 w-5" />
              <span className="text-sm">Você entrou na organização! Redirecionando...</span>
            </div>
          </div>
        )}

        {(state === "ready" || state === "accepting") && (
          <div className="mt-4">
            <p className="text-slate-400 text-sm mb-6">
              Este link te dá acesso à organização
              {orgName ? <> <strong className="text-white">{orgName}</strong></> : ""}.
              {!user && " Faça login ou crie uma conta para entrar."}
            </p>

            {user ? (
              <button
                onClick={handleAccept}
                disabled={state === "accepting"}
                className="w-full flex items-center justify-center gap-2 bg-indigo-600 hover:bg-indigo-500 text-white font-semibold py-3 rounded-xl transition-colors"
              >
                {state === "accepting" && <Loader2 className="h-4 w-4 animate-spin" />}
                Entrar na organização
              </button>
            ) : (
              <div className="space-y-3">
                <Link
                  href={`/auth/login?callbackUrl=/join/${token}`}
                  className="block w-full bg-indigo-600 hover:bg-indigo-500 text-white font-semibold py-3 rounded-xl transition-colors"
                >
                  Entrar com conta existente
                </Link>
                <Link
                  href={`/auth/register?callbackUrl=/join/${token}`}
                  className="block w-full border border-slate-700 hover:border-slate-600 text-slate-300 font-semibold py-3 rounded-xl transition-colors"
                >
                  Criar nova conta
                </Link>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
