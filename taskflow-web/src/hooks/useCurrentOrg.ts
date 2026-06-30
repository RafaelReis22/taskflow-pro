import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import type { Organization } from "@/lib/types";

/** Busca as organizações do usuário autenticado e popula o useOrgStore —
 * necessário em qualquer carregamento novo de sessão (refresh, nova aba),
 * já que o onboarding só define currentOrg na hora da criação. */
export function useCurrentOrg() {
  const { currentOrg, setCurrentOrg } = useOrgStore();

  const query = useQuery({
    queryKey: ["organizations", "me"],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Organization[] }>("/organizations/me");
      return res.data.data;
    },
    staleTime: 5 * 60 * 1000,
    retry: false,
  });

  useEffect(() => {
    if (!query.data || query.data.length === 0) return;

    // currentOrg persistido pode não existir mais na lista (removido,
    // usuário perdeu acesso) — nesse caso cai pro primeiro da lista em vez
    // de manter uma organização morta selecionada.
    const stillValid = currentOrg && query.data.some((org) => org.id === currentOrg.id);
    if (!currentOrg || !stillValid) {
      setCurrentOrg(query.data[0] ?? null);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [query.data, currentOrg, setCurrentOrg]);

  return {
    organizations: query.data ?? [],
    hasOrganization: (query.data?.length ?? 0) > 0,
    isLoading: query.isPending,
  };
}
