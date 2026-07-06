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

export default function InvitePage() {
  const { token } = useParams<{ token: string }>();
  const router = useRouter();
  // useAuthStore sozinho nunca é hidratado nessa página — só
  // useCurrentUser() de fato busca /users/me/profile e popula o estado.
  // Sem isso, mesmo logado a página sempre mostrava "Faça login".
  const { user, isLoading: isLoadingUser } = useCurrentUser({ silent: true });
  const [state, setState] = useState<State>("loading");
  const [errorMsg, setErrorMsg] = useState("");
  const [orgName, setOrgName] = useState("");

  useEffect(() => {
    if (!token) return;
    apiClient.get(`/invitations/preview?token=${token}`)
      .then((r) => {
        setOrgName(r.data.data?.organizationName ?? "");
        setState("ready");
      })
      .catch((err) => {
        // err.response.data.error é só o texto genérico do status HTTP
        // ("Forbidden", "Bad Request") — a mensagem de negócio real (ex:
        // "Este convite pertence a outro e-mail") fica em .message.
        // getErrorMessage já centraliza essa extração corretamente.
        setErrorMsg(getErrorMessage(err) || "Convite inválido ou expirado.");
        setState("error");
      });
  }, [token]);

  // Salva assim que a página monta, sem esperar a checagem assíncrona
  // de "está logado?" terminar — se a pessoa clicar em "Entrar com
  // conta existente"/"Criar nova conta" antes dessa checagem resolver
  // (ela é rápida o bastante pra isso acontecer de verdade), o token
  // nunca era salvo e o retorno automático depois do login não
  // funcionava. Cadastro sem conta exige verificação de e-mail antes
  // do primeiro login, então são no mínimo 3 navegações de página até
  // voltar aqui — salvar cedo garante que sobrevive a todas.
  useEffect(() => {
    if (token) savePendingInvite("invite", token);
  }, [token]);

  // Se a checagem terminar e a pessoa já estava logada o tempo todo,
  // não precisa do valor salvo — descarta pra não sequestrar um login
  // futuro sem relação nenhuma com este convite.
  useEffect(() => {
    if (!isLoadingUser && user) takePendingInvite();
  }, [isLoadingUser, user]);

  async function handleAccept() {
    if (!user) {
      router.push(`/auth/login?callbackUrl=/invite/${token}`);
      return;
    }
    setState("accepting");
    try {
      const orgId = await resolveOrgId();
      await apiClient.post(`/organizations/${orgId}/invitations/accept?token=${token}`);
      setState("success");
      setTimeout(() => router.push("/dashboard"), 2000);
    } catch (err: unknown) {
      setErrorMsg(getErrorMessage(err) || "Erro ao aceitar convite.");
      setState("error");
    }
  }

  async function resolveOrgId(): Promise<string> {
    const r = await apiClient.get(`/invitations/preview?token=${token}`);
    return r.data.data.organizationId;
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
            <span>Verificando convite...</span>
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
              <span className="text-sm">Convite aceito! Redirecionando...</span>
            </div>
          </div>
        )}

        {(state === "ready" || state === "accepting") && (
          <div className="mt-4">
            <p className="text-slate-400 text-sm mb-6">
              Você foi convidado para entrar na organização
              {orgName ? <> <strong className="text-white">{orgName}</strong></> : ""}.
              {!user && " Faça login ou crie uma conta para aceitar."}
            </p>

            {user ? (
              <button
                onClick={handleAccept}
                disabled={state === "accepting"}
                className="w-full flex items-center justify-center gap-2 bg-indigo-600 hover:bg-indigo-500 text-white font-semibold py-3 rounded-xl transition-colors"
              >
                {state === "accepting" && <Loader2 className="h-4 w-4 animate-spin" />}
                Aceitar convite
              </button>
            ) : (
              <div className="space-y-3">
                <Link
                  href={`/auth/login?callbackUrl=/invite/${token}`}
                  className="block w-full bg-indigo-600 hover:bg-indigo-500 text-white font-semibold py-3 rounded-xl transition-colors"
                >
                  Entrar com conta existente
                </Link>
                <Link
                  href={`/auth/register?callbackUrl=/invite/${token}`}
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
