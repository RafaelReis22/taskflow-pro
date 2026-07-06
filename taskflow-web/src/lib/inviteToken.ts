import type { PendingInviteKind } from "@/lib/pendingInvite";

export interface ParsedInviteLink {
  kind: PendingInviteKind;
  token: string;
}

// Aceita tanto o link completo (copiado do e-mail ou do link geral da
// organização) quanto só o token — o usuário não deveria precisar saber
// que uma coisa é "o token" e a outra é "o link", só colar o que
// recebeu. Reconhece os dois formatos de link que o app gera:
// /invite/{token} (convite por e-mail) e /join/{token} (link geral).
export function extractInviteToken(input: string): ParsedInviteLink | null {
  const trimmed = input.trim();
  if (!trimmed) return null;

  const inviteMatch = trimmed.match(/\/invite\/([^/?#\s]+)/);
  if (inviteMatch?.[1]) return { kind: "invite", token: inviteMatch[1] };

  const joinMatch = trimmed.match(/\/join\/([^/?#\s]+)/);
  if (joinMatch?.[1]) return { kind: "join", token: joinMatch[1] };

  // Só o token colado, sem link — não dá pra saber se é de um convite
  // por e-mail ou do link geral só pelo formato (ambos são strings
  // aleatórias equivalentes). Assume convite por e-mail, que é o caso
  // mais comum de alguém copiar só o código em vez do link inteiro.
  if (/^[A-Za-z0-9_-]{16,}$/.test(trimmed)) return { kind: "invite", token: trimmed };

  return null;
}
