import * as AvatarPrimitive from "@radix-ui/react-avatar";
import { cn, initials } from "@/lib/utils";

interface AvatarProps {
  src?: string | null;
  name?: string;
  size?: "xs" | "sm" | "md" | "lg" | "xl";
  className?: string;
}

const sizeMap = {
  xs: "size-6 text-[10px]",
  sm: "size-8 text-xs",
  md: "size-10 text-sm",
  lg: "size-12 text-base",
  xl: "size-16 text-lg",
};

// O backend devolve avatarUrl no formato da própria API (/api/v1/...),
// mas o frontend só fala com o backend através do proxy BFF (/api/...,
// sem a versão) — corrige aqui pra não precisar tratar em cada tela que
// usa <Avatar>.
export function normalizeAvatarSrc(src?: string | null): string | undefined {
  if (!src) return undefined;
  return src.startsWith("/api/v1/") ? src.replace("/api/v1/", "/api/") : src;
}

// Cada pessoa ganha sempre a mesma cor (derivada do nome), pra ser
// reconhecível de relance nos cartões do quadro. Tons escuros o bastante
// pra iniciais brancas passarem em contraste AA.
const AVATAR_COLORS: readonly [string, ...string[]] = ["#1f845a", "#0c66e4", "#c25100", "#6e3fd6", "#227d9b", "#ae4787"];

export function avatarColor(name?: string): string {
  if (!name) return AVATAR_COLORS[0];
  let hash = 0;
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  return AVATAR_COLORS[hash % AVATAR_COLORS.length] ?? AVATAR_COLORS[0];
}

export function Avatar({ src, name, size = "md", className }: AvatarProps) {
  const fallbackInitials = name ? initials(name) : "?";
  const normalizedSrc = normalizeAvatarSrc(src);

  return (
    <AvatarPrimitive.Root
      className={cn(
        "relative flex shrink-0 overflow-hidden rounded-full",
        sizeMap[size],
        className
      )}
    >
      {normalizedSrc && (
        <AvatarPrimitive.Image
          src={normalizedSrc}
          alt={name ?? "avatar"}
          className="aspect-square h-full w-full object-cover"
        />
      )}
      <AvatarPrimitive.Fallback
        className={cn(
          "flex h-full w-full items-center justify-center rounded-full font-semibold text-white"
        )}
        style={{ backgroundColor: avatarColor(name) }}
      >
        {fallbackInitials}
      </AvatarPrimitive.Fallback>
    </AvatarPrimitive.Root>
  );
}

export function AvatarGroup({
  users,
  max = 4,
  size = "sm",
}: {
  users: Array<{ id: string; name: string; avatarUrl: string | null }>;
  max?: number;
  size?: AvatarProps["size"];
}) {
  const visible = users.slice(0, max);
  const overflow = users.length - max;

  return (
    <div className="flex -space-x-2">
      {visible.map((u) => (
        <div key={u.id} className="ring-2 ring-[var(--color-surface)] rounded-full">
          <Avatar src={u.avatarUrl} name={u.name} size={size} />
        </div>
      ))}
      {overflow > 0 && (
        <div
          className={cn(
            "ring-2 ring-[var(--color-surface)] rounded-full flex items-center justify-center",
            "bg-[var(--color-surface-raised)] text-[var(--color-text-muted)] font-medium text-xs",
            sizeMap[size]
          )}
        >
          +{overflow}
        </div>
      )}
    </div>
  );
}
