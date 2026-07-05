import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { apiClient } from "@/lib/api/axios";
import { useAuthStore } from "@/store/auth";
import type { User } from "@/lib/types";

interface UserProfileResponse {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  avatarUrl: string | null;
  mfaEnabled: boolean;
  createdAt: string;
  role: string;
}

interface UseCurrentUserOptions {
  /** Não dispara o redirect global de sessão expirada — usar em páginas
   * públicas (ex: /invite/[token]) que já tratam "deslogado" na própria UI. */
  silent?: boolean;
}

export function useCurrentUser(options?: UseCurrentUserOptions) {
  const { user, setUser, setHydrated } = useAuthStore();

  const query = useQuery({
    queryKey: ["users", "me"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: UserProfileResponse }>("/users/me/profile", {
        skipAuthRedirect: options?.silent,
      });
      const profile = res.data.data;
      const normalized: User = {
        id: profile.id,
        email: profile.email,
        name: `${profile.firstName} ${profile.lastName}`.trim(),
        firstName: profile.firstName,
        lastName: profile.lastName,
        avatarUrl: profile.avatarUrl,
        // Antes ficava preso em user?.role ?? "MEMBER" — nunca refletia o
        // papel real do backend, só reaproveitava o que já estava em
        // memória (ou um fallback fixo). /users/me/profile agora devolve
        // role de verdade.
        role: (profile.role as User["role"]) ?? "USER",
        organizationId: user?.organizationId ?? "",
        createdAt: profile.createdAt,
      };
      return normalized;
    },
    staleTime: 5 * 60 * 1000,
    retry: false,
  });

  useEffect(() => {
    if (query.data) setUser(query.data);
    if (!query.isPending) setHydrated();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query.data, query.isPending, setUser, setHydrated]);

  return { user: user ?? query.data ?? null, isLoading: query.isPending };
}
