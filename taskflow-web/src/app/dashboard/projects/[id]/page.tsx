import { Topbar } from "@/components/layout/Topbar";
import { ProjectBoardLayout } from "@/components/project/ProjectBoardLayout";
import { ProjectMembersButton } from "@/components/project/ProjectMembersButton";
import { ProjectBreadcrumb } from "@/components/project/ProjectBreadcrumb";

interface Props {
  params: Promise<{ id: string }>;
}

export default async function ProjectPage({ params }: Props) {
  const { id } = await params;
  return (
    <>
      <Topbar title="Quadro" breadcrumb={<ProjectBreadcrumb projectId={id} />}>
        <ProjectMembersButton projectId={id} />
      </Topbar>
      <main className="flex-1 overflow-hidden flex gap-0">
        <ProjectBoardLayout projectId={id} />
      </main>
    </>
  );
}
