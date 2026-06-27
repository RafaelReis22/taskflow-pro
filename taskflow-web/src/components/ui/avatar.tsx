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
          "flex h-full w-full items-center justify-center rounded-full font-semibold",
          "bg-[var(--color-accent)] text-white"
        )}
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
