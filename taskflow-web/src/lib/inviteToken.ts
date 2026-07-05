// Aceita tanto o link completo (copiado do e-mail) quanto só o token —
// o usuário não deveria precisar saber que uma coisa é "o token" e a
// outra é "o link", só colar o que recebeu.
export function extractInviteToken(input: string): string | null {
  const trimmed = input.trim();
  if (!trimmed) return null;
  const match = trimmed.match(/\/invite\/([^/?#\s]+)/);
  if (match?.[1]) return match[1];
  if (/^[A-Za-z0-9_-]{16,}$/.test(trimmed)) return trimmed;
  return null;
}
