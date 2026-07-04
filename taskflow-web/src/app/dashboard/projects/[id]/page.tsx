import { Topbar } from "@/components/layout/Topbar";
import { KanbanBoard } from "@/components/tasks/KanbanBoard";
import { ActivityFeed } from "@/components/project/ActivityFeed";
import { ProjectMembersButton } from "@/components/project/ProjectMembersButton";

interface Props {
  params: Promise<{ id: string }>;
}

export default async function ProjectPage({ params }: Props) {
  const { id } = await params;
  return (
    <>
      <Topbar title="Quadro de tarefas">
        <ProjectMembersButton projectId={id} />
      </Topbar>
      <main className="flex-1 overflow-hidden flex gap-0">
        <div className="flex-1 overflow-hidden">
          <KanbanBoard projectId={id} />
        </div>
        <aside className="w-72 shrink-0 border-l border-[var(--color-border)] overflow-y-auto p-4 hidden xl:block">
          <h2 className="text-xs font-semibold text-[var(--color-text-muted)] uppercase tracking-wider mb-3">
            Atividade recente
          </h2>
          <ActivityFeed projectId={id} />
        </aside>
      </main>
    </>
  );
}
