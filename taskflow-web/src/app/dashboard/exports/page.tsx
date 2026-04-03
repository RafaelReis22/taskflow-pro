import { Topbar } from "@/components/layout/Topbar";
import { ExportsView } from "@/components/exports/ExportsView";

export default function ExportsPage() {
  return (
    <>
      <Topbar title="Exportações" />
      <main className="flex-1 overflow-y-auto p-6">
        <ExportsView />
      </main>
    </>
  );
}
