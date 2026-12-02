"use client";

import { useState } from "react";
import { Users } from "lucide-react";
import { ProjectMembersDialog } from "./ProjectMembersDialog";
import { AvatarGroup } from "@/components/ui/avatar";
import { useProjectMembers } from "@/hooks/useOrgData";
import { useOrgStore } from "@/store/org";

interface ProjectMembersButtonProps {
  projectId: string;
}

export function ProjectMembersButton({ projectId }: ProjectMembersButtonProps) {
  const [open, setOpen] = useState(false);
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const { data: members = [] } = useProjectMembers(projectId);

  if (!orgId) return null;

  return (
    <>
      <div className="flex items-center gap-2">
        {members.length > 0 && (
          <AvatarGroup
            users={members.map((m) => ({
              id: m.userId,
              name: `${m.firstName} ${m.lastName}`,
              avatarUrl: null,
            }))}
            max={3}
            size="sm"
          />
        )}
        <button
          type="button"
          onClick={() => setOpen(true)}
          className="flex items-center gap-1.5 h-9 px-3 rounded-md text-sm font-medium text-[var(--color-text-muted)] bg-[var(--color-surface)] border border-[var(--color-border)] hover:border-[var(--color-text-muted)] hover:text-[var(--color-text)] transition-colors"
        >
          <Users className="size-3.5" aria-hidden="true" />
          <span className="hidden sm:inline">Membros</span>
        </button>
      </div>
      <ProjectMembersDialog
        open={open}
        onClose={() => setOpen(false)}
        orgId={orgId}
        projectId={projectId}
      />
    </>
  );
}
