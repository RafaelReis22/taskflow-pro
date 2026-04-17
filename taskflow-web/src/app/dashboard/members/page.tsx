import { MembersView } from "@/components/members/MembersView";
import { Topbar } from "@/components/layout/Topbar";

export default function MembersPage() {
  return (
    <>
      <Topbar title="Membros" />
      <main className="flex-1 overflow-y-auto p-6">
        <MembersView />
      </main>
    </>
  );
}
