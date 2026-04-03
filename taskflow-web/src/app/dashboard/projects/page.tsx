import { Topbar } from "@/components/layout/Topbar";
import { ProjectsView } from "@/components/projects/ProjectsView";

export default function ProjectsPage() {
  return (
    <>
      <Topbar title="Projetos" />
      <main className="flex-1 overflow-y-auto p-6">
        <ProjectsView />
      </main>
    </>
  );
}
