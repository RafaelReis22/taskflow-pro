import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { apiClient } from "@/lib/api/axios";
import { useAuthStore } from "@/store/auth";
import type { User } from "@/lib/types";

export function useCurrentUser() {
  const { user, setUser, setHydrated } = useAuthStore();

  const query = useQuery({
    queryKey: ["users", "me"],
    queryFn: async () => {
      const res = await apiClient.get<User>("/users/me");
      return res.data;
    },
    staleTime: 5 * 60 * 1000,
    retry: false,
  });

  useEffect(() => {
    if (query.data) setUser(query.data);
    if (!query.isPending) setHydrated();
  }, [query.data, query.isPending, setUser, setHydrated]);

  return { user: user ?? query.data ?? null, isLoading: query.isPending };
}
