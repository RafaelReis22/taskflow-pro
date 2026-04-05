import { Topbar } from "@/components/layout/Topbar";
import { SettingsView } from "@/components/settings/SettingsView";

export default function SettingsPage() {
  return (
    <>
      <Topbar title="Configurações" />
      <main className="flex-1 overflow-y-auto p-6">
        <SettingsView />
      </main>
    </>
  );
}
