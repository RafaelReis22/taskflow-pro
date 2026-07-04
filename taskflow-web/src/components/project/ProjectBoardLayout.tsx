"use client";

import { KanbanBoard } from "@/components/tasks/KanbanBoard";
import { ActivityFeed } from "@/components/project/ActivityFeed";
import { ActivityPanelProvider, useActivityPanel } from "@/components/project/ActivityPanelContext";

function BoardWithActivityAside({ projectId }: { projectId: string }) {
  const { open } = useActivityPanel();
  return (
    <>
      <div className="flex-1 overflow-hidden">
        <KanbanBoard projectId={projectId} />
      </div>
      {open && (
        <aside className="w-72 shrink-0 border-l border-[var(--color-border)] overflow-y-auto p-4">
          <h2 className="text-xs font-semibold text-[var(--color-text-muted)] uppercase tracking-wider mb-3">
            Atividade recente
          </h2>
          <ActivityFeed projectId={projectId} />
        </aside>
      )}
    </>
  );
}

export function ProjectBoardLayout({ projectId }: { projectId: string }) {
  return (
    <ActivityPanelProvider>
      <BoardWithActivityAside projectId={projectId} />
    </ActivityPanelProvider>
  );
}
