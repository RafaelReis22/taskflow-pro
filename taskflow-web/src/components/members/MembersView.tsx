"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { UserPlus, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Avatar } from "@/components/ui/avatar";
import { Badge } from "@/components/ui/badge";
import { Spinner } from "@/components/ui/spinner";
import { InviteMemberDialog } from "./InviteMemberDialog";
import { OrgInviteLinkCard } from "./OrgInviteLinkCard";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { useOrgStore } from "@/store/org";
import { formatDate } from "@/lib/utils";
import type { Member, UserRole } from "@/lib/types";

const roleConfig: Record<UserRole, { label: string; variant: "success" | "info" | "muted" }> = {
  OWNER: { label: "Proprietário", variant: "success" },
  ADMIN: { label: "Admin", variant: "info" },
  MEMBER: { label: "Membro", variant: "muted" },
  SYSTEM_ADMIN: { label: "Admin Sistema", variant: "info" },
  USER: { label: "Membro", variant: "muted" },
};

export function MembersView() {
  const { user } = useCurrentUser();
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const [inviteOpen, setInviteOpen] = useState(false);

  const { data: members = [], isLoading } = useQuery({
    queryKey: ["members", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Member[] }>(
        `/organizations/${orgId}/members`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  // O papel do usuário na organização (OWNER/ADMIN/MEMBER/VIEWER) não vem no
  // login nem em /users/me/profile — só existe na lista de membros. "role"
  // no objeto de sessão é o papel de sistema do Spring Security (ROLE_USER),
  // sem relação com permissão dentro da organização.
  const myMembership = members.find((m) => m.userId === user?.id);
  const canInvite = myMembership?.role === "OWNER" || myMembership?.role === "ADMIN";

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="relative flex items-center justify-between overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <div className="relative">
          <h2 className="text-xl font-bold text-[var(--color-text)]">Membros</h2>
          <p className="text-sm text-[var(--color-text-muted)]">
            {members.length} membro{members.length !== 1 ? "s" : ""} na organização
          </p>
        </div>
        {canInvite && (
          <Button size="sm" onClick={() => setInviteOpen(true)} className="relative">
            <UserPlus className="size-4" aria-hidden="true" />
            Convidar
          </Button>
        )}
      </div>

      {canInvite && orgId && <OrgInviteLinkCard orgId={orgId} />}

      {isLoading ? (
        <div className="flex h-64 items-center justify-center">
          <Spinner size="lg" />
        </div>
      ) : members.length === 0 ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <Users className="size-10 text-[var(--color-text-muted)] mb-4" aria-hidden="true" />
          <h3 className="text-base font-semibold text-[var(--color-text)]">
            Nenhum membro encontrado
          </h3>
          <p className="mt-1 text-sm text-[var(--color-text-muted)]">
            Convide pessoas para colaborar na sua organização.
          </p>
        </div>
      ) : (
        <ul className="divide-y divide-[var(--color-border)] rounded-xl border border-[var(--color-border)] bg-[var(--color-surface)]">
          {members.map((member) => {
            const { label, variant } = roleConfig[member.role];
            const fullName = `${member.firstName} ${member.lastName}`.trim();
            const isOwnerOrAdmin = member.role === "OWNER" || member.role === "ADMIN";
            return (
              <li
                key={member.id}
                className="flex items-center gap-4 px-5 py-4 transition-colors hover:bg-[var(--color-surface-raised)]"
              >
                <Avatar
                  name={fullName}
                  size="md"
                  className={isOwnerOrAdmin ? "ring-2 ring-[var(--color-accent)]/30 ring-offset-2 ring-offset-[var(--color-surface)]" : undefined}
                />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium text-[var(--color-text)] truncate">
                    {fullName}
                  </p>
                  <p className="text-xs text-[var(--color-text-muted)] truncate">
                    {member.email}
                  </p>
                </div>
                <div className="flex items-center gap-3 shrink-0">
                  <Badge variant={variant}>{label}</Badge>
                  <span className="text-xs text-[var(--color-text-muted)] hidden sm:block">
                    Desde {formatDate(member.joinedAt)}
                  </span>
                </div>
              </li>
            );
          })}
        </ul>
      )}

      {orgId && (
        <InviteMemberDialog
          open={inviteOpen}
          orgId={orgId}
          onClose={() => setInviteOpen(false)}
        />
      )}
    </div>
  );
}
