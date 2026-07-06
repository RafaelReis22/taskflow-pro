"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { useQueryClient } from "@tanstack/react-query";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { trackEvent } from "@/lib/analytics";
import { slugify } from "@/lib/utils";
import { CheckCircle, Building2, UserPlus, FolderOpen, ArrowRight, Loader2, LogOut, Copy, Check } from "lucide-react";
import type { Organization } from "@/lib/types";
import { extractInviteToken } from "@/lib/inviteToken";

type Step = "org" | "invite" | "project";

interface OrgForm { name: string; }
interface InviteForm { email: string; }
interface ProjectForm { name: string; description: string; }
interface JoinForm { link: string; }

const STEPS: { id: Step; label: string; icon: typeof Building2 }[] = [
  { id: "org", label: "Sua organização", icon: Building2 },
  { id: "invite", label: "Convidar membro", icon: UserPlus },
  { id: "project", label: "Primeiro projeto", icon: FolderOpen },
];

export default function OnboardingPage() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { setCurrentOrg } = useOrgStore();
  const [step, setStep] = useState<Step>("org");
  const [loading, setLoading] = useState(false);
  const [orgId, setOrgId] = useState<string | null>(null);
  const [showJoin, setShowJoin] = useState(false);
  const [inviteLink, setInviteLink] = useState<string | null>(null);
  const [linkCopied, setLinkCopied] = useState(false);

  async function copyInviteLink() {
    if (!inviteLink) return;
    await navigator.clipboard.writeText(inviteLink);
    setLinkCopied(true);
    setTimeout(() => setLinkCopied(false), 2000);
  }

  const orgForm = useForm<OrgForm>();
  const inviteForm = useForm<InviteForm>();
  const projectForm = useForm<ProjectForm>();
  const joinForm = useForm<JoinForm>();

  function handleJoin(data: JoinForm) {
    const parsed = extractInviteToken(data.link);
    if (!parsed) {
      joinForm.setError("link", { message: "Cole o link do e-mail de convite ou o código recebido" });
      return;
    }
    router.push(`/${parsed.kind}/${parsed.token}`);
  }

  // Onboarding não tinha nenhuma saída — quem caísse aqui por engano (ou
  // quisesse entrar com outra conta) ficava preso sem jeito de voltar
  // pro login.
  async function handleLogout() {
    try {
      await apiClient.post("/auth/logout", {});
    } finally {
      router.push("/auth/login");
      router.refresh();
    }
  }

  const currentIndex = STEPS.findIndex((s) => s.id === step);

  async function handleOrg(data: OrgForm) {
    setLoading(true);
    try {
      const slug = slugify(data.name) || `org-${Date.now()}`;
      const res = await apiClient.post("/organizations", { name: data.name, slug });
      const org = res.data.data;
      // Atualiza o cache do useCurrentOrg/OrgBootstrap na hora — sem isso,
      // ele continua achando (cache de 5min) que o usuário não tem
      // organização e manda de volta pro onboarding assim que a gente
      // navega pro dashboard, criando um loop.
      queryClient.setQueryData<Organization[]>(["organizations", "me"], (old) => [
        ...(old ?? []),
        org,
      ]);
      setOrgId(org.id);
      setCurrentOrg(org);
      setStep("invite");
    } catch {
      orgForm.setError("name", { message: "Não foi possível criar a organização" });
    } finally {
      setLoading(false);
    }
  }

  async function handleInvite(data: InviteForm) {
    if (!orgId) return;
    setLoading(true);
    try {
      const res = await apiClient.post<{ data: { inviteLink: string } }>(
        `/organizations/${orgId}/invitations`,
        { email: data.email, role: "MEMBER" }
      );
      // Fica no passo em vez de avançar direto — o e-mail pode demorar
      // ou nem chegar, e o link/WhatsApp funcionam na hora.
      setInviteLink(res.data.data.inviteLink);
    } catch {
      /* convite falhou — seguir mesmo assim */
      setStep("project");
    } finally {
      setLoading(false);
    }
  }

  async function handleProject(data: ProjectForm) {
    if (!orgId) return;
    setLoading(true);
    try {
      const slug = slugify(data.name) || `projeto-${Date.now()}`;
      await apiClient.post(`/organizations/${orgId}/projects`, {
        name: data.name,
        slug,
        description: data.description || null,
        visibility: "PRIVATE",
      });
      trackEvent("Activation");
      router.push("/dashboard");
    } catch {
      projectForm.setError("name", { message: "Não foi possível criar o projeto" });
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="relative min-h-screen overflow-hidden bg-white dark:bg-slate-950 flex items-center justify-center p-4">
      {/* Mesma malha de gradiente do resto do redesign — a tela de
          onboarding é a primeira coisa que um usuário recém-cadastrado vê,
          não fazia sentido deixar de fora enquanto login/landing já tinham
          o tratamento. */}
      <div
        className="animate-aurora pointer-events-none absolute -top-32 -left-20 h-[32rem] w-[32rem] rounded-full blur-3xl"
        aria-hidden="true"
        style={{ background: "radial-gradient(circle, oklch(68% 0.19 265 / 0.35), transparent 70%)" }}
      />
      <div
        className="animate-aurora-delay pointer-events-none absolute bottom-[-10rem] right-[-8rem] h-[28rem] w-[28rem] rounded-full blur-3xl"
        aria-hidden="true"
        style={{ background: "radial-gradient(circle, oklch(72% 0.18 320 / 0.28), transparent 70%)" }}
      />
      <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.1] mix-blend-overlay" aria-hidden="true" />

      <button
        type="button"
        onClick={handleLogout}
        className="absolute top-4 right-4 flex items-center gap-1.5 text-sm text-slate-500 dark:text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 transition-colors"
      >
        <LogOut size={15} />
        Sair
      </button>

      <div className="relative w-full max-w-lg">
        {/* Logo + heading */}
        <div className="text-center mb-8">
          <div className="inline-flex items-center justify-center w-12 h-12 rounded-xl bg-indigo-600 mb-4">
            <span className="text-white font-bold text-xl">T</span>
          </div>
          <h1 className="text-2xl font-bold text-slate-900 dark:text-white">Bem-vindo ao TaskFlow Pro</h1>
          <p className="text-slate-500 dark:text-slate-400 mt-1">Configure sua conta em 3 passos rápidos</p>
        </div>

        {/* Step indicators */}
        <div className="flex items-center justify-between mb-8">
          {STEPS.map((s, i) => {
            const done = currentIndex > i;
            const active = s.id === step;
            return (
              <div key={s.id} className="flex items-center flex-1">
                <div className="flex flex-col items-center">
                  <div className={`
                    flex items-center justify-center w-9 h-9 rounded-full border-2 transition-all
                    ${done ? "bg-indigo-600 border-indigo-600" : active ? "border-indigo-600 bg-white dark:bg-slate-900" : "border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-900"}
                  `}>
                    {done
                      ? <CheckCircle size={18} className="text-white" />
                      : <s.icon size={16} className={active ? "text-indigo-600" : "text-slate-400"} />
                    }
                  </div>
                  <span className={`text-xs mt-1 font-medium ${active ? "text-indigo-600" : done ? "text-slate-700 dark:text-slate-300" : "text-slate-400"}`}>
                    {s.label}
                  </span>
                </div>
                {i < STEPS.length - 1 && (
                  <div className={`flex-1 h-px mx-2 mb-5 ${done ? "bg-indigo-600" : "bg-slate-200 dark:bg-slate-800"}`} />
                )}
              </div>
            );
          })}
        </div>

        {/* Cards */}
        <div className="bg-white dark:bg-slate-900 rounded-2xl border border-slate-200 dark:border-slate-800 shadow-xl shadow-slate-300/30 dark:shadow-black/40 p-6">
          {step === "org" && (
            <>
              <form onSubmit={orgForm.handleSubmit(handleOrg)} className="space-y-5">
                <div>
                  <h2 className="text-lg font-semibold text-slate-900 dark:text-white mb-1">Nome da organização</h2>
                  <p className="text-sm text-slate-500 dark:text-slate-400">Como sua empresa ou time será chamado</p>
                </div>
                <div>
                  <input
                    {...orgForm.register("name", { required: "Nome obrigatório", minLength: { value: 2, message: "Mínimo 2 caracteres" } })}
                    placeholder="Ex: Acme Corp, Meu Time..."
                    className="w-full px-4 py-3 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                  />
                  {orgForm.formState.errors.name && (
                    <p className="text-red-500 text-xs mt-1">{orgForm.formState.errors.name.message}</p>
                  )}
                </div>
                <button type="submit" disabled={loading}
                  className="w-full flex items-center justify-center gap-2 py-3 px-4 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-medium transition-colors disabled:opacity-50">
                  {loading ? <Loader2 size={16} className="animate-spin" /> : <ArrowRight size={16} />}
                  Criar organização
                </button>
              </form>

              {/* Cadastro normal sempre empurrava pra cá, sem nenhum jeito
                  de dizer "não quero criar, já fui convidado pra outra
                  organização" — a única forma de entrar via convite era
                  clicando o link direto do e-mail antes de se cadastrar.
                  Formulário separado do de cima (HTML não permite <form>
                  aninhado). */}
              <div className="text-center pt-4">
                {showJoin ? (
                  <form
                    onSubmit={joinForm.handleSubmit(handleJoin)}
                    className="space-y-2 text-left"
                  >
                    <p className="text-xs text-slate-500 dark:text-slate-400">
                      Encontre o link no e-mail de convite que você recebeu e cole abaixo.
                    </p>
                    <input
                      {...joinForm.register("link", { required: true })}
                      placeholder="Cole aqui o link ou código do convite"
                      className="w-full px-4 py-2.5 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                    />
                    {joinForm.formState.errors.link && (
                      <p className="text-red-500 text-xs">{joinForm.formState.errors.link.message}</p>
                    )}
                    <button
                      type="submit"
                      className="w-full py-2.5 px-4 border border-slate-200 dark:border-slate-700 text-slate-700 dark:text-slate-200 rounded-lg font-medium hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors text-sm"
                    >
                      Continuar com o convite
                    </button>
                  </form>
                ) : (
                  <button
                    type="button"
                    onClick={() => setShowJoin(true)}
                    className="text-sm text-indigo-600 dark:text-indigo-400 hover:underline"
                  >
                    Já tenho um convite
                  </button>
                )}
              </div>
            </>
          )}

          {step === "invite" && (
            inviteLink ? (
              <div className="space-y-5">
                <div>
                  <h2 className="text-lg font-semibold text-slate-900 dark:text-white mb-1">Convite criado</h2>
                  <p className="text-sm text-slate-500 dark:text-slate-400">
                    O e-mail pode demorar a chegar (ou cair em spam) — este link funciona
                    imediatamente, por qualquer canal.
                  </p>
                </div>
                <div className="flex gap-2">
                  <input
                    readOnly
                    value={inviteLink}
                    className="w-full px-4 py-3 rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800 text-slate-900 dark:text-white text-xs focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={copyInviteLink}
                    className="shrink-0 px-4 rounded-lg border border-slate-200 dark:border-slate-700 hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors"
                  >
                    {linkCopied ? (
                      <Check size={16} className="text-emerald-600" />
                    ) : (
                      <Copy size={16} className="text-slate-500 dark:text-slate-400" />
                    )}
                  </button>
                </div>
                <a
                  href={`https://wa.me/?text=${encodeURIComponent(`Você foi convidado para o TaskFlow Pro! Entre por aqui: ${inviteLink}`)}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="flex items-center justify-center gap-2 w-full py-3 px-4 rounded-lg font-medium text-sm text-white bg-[#25D366] hover:opacity-90 transition-opacity"
                >
                  Enviar pelo WhatsApp
                </a>
                <button type="button" onClick={() => setStep("project")}
                  className="w-full flex items-center justify-center gap-2 py-3 px-4 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-medium transition-colors">
                  <ArrowRight size={16} />
                  Continuar
                </button>
              </div>
            ) : (
              <form onSubmit={inviteForm.handleSubmit(handleInvite)} className="space-y-5">
                <div>
                  <h2 className="text-lg font-semibold text-slate-900 dark:text-white mb-1">Convide alguém</h2>
                  <p className="text-sm text-slate-500 dark:text-slate-400">Adicione um colega à sua organização (opcional)</p>
                </div>
                <div>
                  <input
                    {...inviteForm.register("email")}
                    type="email"
                    placeholder="colega@empresa.com"
                    className="w-full px-4 py-3 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                  />
                </div>
                <div className="flex gap-3">
                  <button type="button" onClick={() => setStep("project")}
                    className="flex-1 py-3 px-4 border border-slate-200 dark:border-slate-700 text-slate-600 dark:text-slate-300 rounded-lg font-medium hover:bg-slate-50 dark:hover:bg-slate-800 transition-colors text-sm">
                    Pular por agora
                  </button>
                  <button type="submit" disabled={loading}
                    className="flex-1 flex items-center justify-center gap-2 py-3 px-4 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-medium transition-colors disabled:opacity-50 text-sm">
                    {loading ? <Loader2 size={16} className="animate-spin" /> : <ArrowRight size={16} />}
                    Enviar convite
                  </button>
                </div>
              </form>
            )
          )}

          {step === "project" && (
            <form onSubmit={projectForm.handleSubmit(handleProject)} className="space-y-5">
              <div>
                <h2 className="text-lg font-semibold text-slate-900 dark:text-white mb-1">Crie seu primeiro projeto</h2>
                <p className="text-sm text-slate-500 dark:text-slate-400">Organize suas tarefas por projeto</p>
              </div>
              <div className="space-y-3">
                <input
                  {...projectForm.register("name", { required: "Nome obrigatório" })}
                  placeholder="Ex: Lançamento do produto, Redesign..."
                  className="w-full px-4 py-3 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                />
                {projectForm.formState.errors.name && (
                  <p className="text-red-500 text-xs">{projectForm.formState.errors.name.message}</p>
                )}
                <textarea
                  {...projectForm.register("description")}
                  placeholder="Descrição (opcional)"
                  rows={3}
                  className="w-full px-4 py-3 rounded-lg border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-900 dark:text-white focus:outline-none focus:ring-2 focus:ring-indigo-500 text-sm resize-none"
                />
              </div>
              <button type="submit" disabled={loading}
                className="w-full flex items-center justify-center gap-2 py-3 px-4 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-medium transition-colors disabled:opacity-50">
                {loading ? <Loader2 size={16} className="animate-spin" /> : <CheckCircle size={16} />}
                Criar projeto e entrar
              </button>
            </form>
          )}
        </div>

        <p className="text-center text-xs text-slate-400 mt-4">
          Você pode alterar essas configurações a qualquer momento nas configurações da conta.
        </p>
      </div>
    </div>
  );
}
