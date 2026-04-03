import { Topbar } from "@/components/layout/Topbar";
import { DashboardOverview } from "@/components/layout/DashboardOverview";

export default function DashboardPage() {
  return (
    <>
      <Topbar title="Início" />
      <main className="flex-1 overflow-y-auto p-6">
        <DashboardOverview />
      </main>
    </>
  );
}
