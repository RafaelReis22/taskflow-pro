const STORAGE_KEY = "taskflow-pending-invite-token";

// Convite clicado por alguém sem conta precisa sobreviver a cadastro ->
// verificação de e-mail -> login antes de finalmente aceitar o convite —
// três navegações de página inteira que nenhuma delas propaga
// query params entre si. localStorage sobrevive a todas sem precisar
// que cada etapa intermediária saiba do token.
export function savePendingInvite(token: string): void {
  localStorage.setItem(STORAGE_KEY, token);
}

export function takePendingInvite(): string | null {
  const token = localStorage.getItem(STORAGE_KEY);
  if (token) localStorage.removeItem(STORAGE_KEY);
  return token;
}
