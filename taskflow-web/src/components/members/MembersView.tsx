"use client";

import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { UserPlus, Users } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Avatar } from "@/components/ui/avatar";
import { Badge } from "@/components/ui/badge";
import { Spinner } from "@/components/ui/spinner";
import { InviteMemberDialog } from "./InviteMemberDialog";
import { apiClient } from "@/lib/api/axios";
import { useCurrentUser } from "@/hooks/useCurrentUser";
import { formatDate } from "@/lib/utils";
import type { Member, UserRole } from "@/lib/types";

const roleConfig: Record<UserRole, { label: string; variant: "success" | "info" | "muted" }> = {
  OWNER: { label: "Proprietário", variant: "success" },
  ADMIN: { label: "Admin", variant: "info" },
  MEMBER: { label: "Membro", variant: "muted" },
  SYSTEM_ADMIN: { label: "Admin Sistema", variant: "info" },
};

export function MembersView() {
  const { user } = useCurrentUser();
  const orgId = user?.organizationId;
  const [inviteOpen, setInviteOpen] = useState(false);

  const { data: members = [], isLoading } = useQuery({
    queryKey: ["members", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ content: Member[] }>(
        `/organizations/${orgId}/members`
      );
      return res.data.content;
    },
    enabled: !!orgId,
  });

  const canInvite = user?.role === "OWNER" || user?.role === "ADMIN";

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-xl font-bold text-[var(--color-text)]">Membros</h2>
          <p className="text-sm text-[var(--color-text-muted)]">
            {members.length} membro{members.length !== 1 ? "s" : ""} na organização
          </p>
        </div>
        {canInvite && (
          <Button size="sm" onClick={() => setInviteOpen(true)}>
            <UserPlus className="size-4" aria-hidden="true" />
            Convidar
          </Button>
        )}
      </div>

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
            return (
              <li key={member.id} className="flex items-center gap-4 px-5 py-4">
                <Avatar
                  src={member.user.avatarUrl}
                  name={member.user.name}
                  size="md"
                />
                <div className="flex-1 min-w-0">
                  <p className="text-sm font-medium text-[var(--color-text)] truncate">
                    {member.user.name}
                  </p>
                  <p className="text-xs text-[var(--color-text-muted)] truncate">
                    {member.user.email}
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
