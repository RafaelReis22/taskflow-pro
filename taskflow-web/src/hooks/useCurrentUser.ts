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
}

export function useCurrentUser() {
  const { user, setUser, setHydrated } = useAuthStore();

  const query = useQuery({
    queryKey: ["users", "me"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: UserProfileResponse }>("/users/me/profile");
      const profile = res.data.data;
      const normalized: User = {
        id: profile.id,
        email: profile.email,
        name: `${profile.firstName} ${profile.lastName}`.trim(),
        firstName: profile.firstName,
        lastName: profile.lastName,
        avatarUrl: profile.avatarUrl,
        role: user?.role ?? "MEMBER",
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
