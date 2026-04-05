import { Topbar } from "@/components/layout/Topbar";
import { NotificationsView } from "@/components/notifications/NotificationsView";

export default function NotificationsPage() {
  return (
    <>
      <Topbar title="Notificações" />
      <main className="flex-1 overflow-y-auto p-6">
        <NotificationsView />
      </main>
    </>
  );
}
