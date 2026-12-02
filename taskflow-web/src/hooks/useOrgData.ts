import { useQuery } from "@tanstack/react-query";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import type { Member, Project, ProjectMember, SubscriptionSummary } from "@/lib/types";

/** Queries da organização atual compartilhadas entre telas. As chaves são
 * as mesmas que as mutações já invalidam (["projects", orgId],
 * ["members", orgId]), então criar um projeto ou convidar alguém atualiza
 * a lateral e as páginas juntas. */

export function useProjects() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  return useQuery({
    queryKey: ["projects", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Project[] }>(`/organizations/${orgId}/projects`);
      return res.data.data;
    },
    enabled: !!orgId,
  });
}

export function useMembers() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  return useQuery({
    queryKey: ["members", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Member[] }>(`/organizations/${orgId}/members`);
      return res.data.data;
    },
    enabled: !!orgId,
  });
}

export function useSubscription() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  return useQuery({
    queryKey: ["subscription", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: SubscriptionSummary }>(`/billing/subscription/${orgId}`);
      return res.data.data;
    },
    enabled: !!orgId,
    staleTime: 5 * 60 * 1000,
  });
}

/** Membros de um projeto. `enabled` deixa diálogos buscarem só quando
 * abertos; a chave é a mesma que adicionar/remover membro invalida. */
export function useProjectMembers(projectId: string, { enabled = true }: { enabled?: boolean } = {}) {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  return useQuery({
    queryKey: ["project-members", orgId, projectId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: ProjectMember[] }>(
        `/organizations/${orgId}/projects/${projectId}/members`
      );
      return res.data.data;
    },
    enabled: !!orgId && enabled,
  });
}
