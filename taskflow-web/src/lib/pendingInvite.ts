const STORAGE_KEY = "taskflow-pending-invite";

export type PendingInviteKind = "invite" | "join";

export interface PendingInvite {
  kind: PendingInviteKind;
  token: string;
}

// Convite clicado por alguém sem conta precisa sobreviver a cadastro ->
// verificação de e-mail -> login antes de finalmente aceitar o convite —
// três navegações de página inteira que nenhuma delas propaga
// query params entre si. localStorage sobrevive a todas sem precisar
// que cada etapa intermediária saiba do token. "kind" distingue o
// convite por e-mail (/invite/[token]) do link geral reutilizável da
// organização (/join/[token]) — o fluxo de login precisa saber pra
// qual dos dois voltar.
export function savePendingInvite(kind: PendingInviteKind, token: string): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify({ kind, token }));
}

export function takePendingInvite(): PendingInvite | null {
  const raw = localStorage.getItem(STORAGE_KEY);
  if (!raw) return null;
  localStorage.removeItem(STORAGE_KEY);
  try {
    const parsed = JSON.parse(raw) as PendingInvite;
    if (parsed.kind && parsed.token) return parsed;
    return null;
  } catch {
    return null;
  }
}
