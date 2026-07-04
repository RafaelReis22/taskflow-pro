"use client";

import { useState } from "react";
import { Users } from "lucide-react";
import { ProjectMembersDialog } from "./ProjectMembersDialog";
import { useOrgStore } from "@/store/org";

interface ProjectMembersButtonProps {
  projectId: string;
}

export function ProjectMembersButton({ projectId }: ProjectMembersButtonProps) {
  const [open, setOpen] = useState(false);
  const orgId = useOrgStore((s) => s.currentOrg?.id);

  if (!orgId) return null;

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="flex items-center gap-1.5 h-9 px-3 rounded-lg text-sm text-[var(--color-text-muted)] bg-[var(--color-surface-raised)] border border-[var(--color-border)] hover:border-[var(--color-text-muted)] transition-colors"
      >
        <Users className="size-3.5" aria-hidden="true" />
        <span className="hidden sm:inline">Membros</span>
      </button>
      <ProjectMembersDialog
        open={open}
        onClose={() => setOpen(false)}
        orgId={orgId}
        projectId={projectId}
      />
    </>
  );
}
