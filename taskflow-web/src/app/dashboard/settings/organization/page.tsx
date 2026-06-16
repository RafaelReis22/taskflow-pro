import { Topbar } from "@/components/layout/Topbar";
import { OrganizationSettingsView } from "@/components/settings/OrganizationSettingsView";

export const metadata = { title: "Organização — TaskFlow Pro" };

export default function OrganizationSettingsPage() {
  return (
    <>
      <Topbar title="Organização" />
      <main className="flex-1 overflow-y-auto p-6">
        <OrganizationSettingsView />
      </main>
    </>
  );
}
