import { Topbar } from "@/components/layout/Topbar";
import { KanbanBoard } from "@/components/tasks/KanbanBoard";

interface Props {
  params: Promise<{ id: string }>;
}

export default async function ProjectPage({ params }: Props) {
  const { id } = await params;
  return (
    <>
      <Topbar title="Quadro de tarefas" />
      <main className="flex-1 overflow-hidden">
        <KanbanBoard projectId={id} />
      </main>
    </>
  );
}
