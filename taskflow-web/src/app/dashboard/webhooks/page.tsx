import { Topbar } from "@/components/layout/Topbar";
import { WebhooksView } from "@/components/webhooks/WebhooksView";

export default function WebhooksPage() {
  return (
    <>
      <Topbar title="Webhooks" />
      <main className="flex-1 overflow-y-auto p-6">
        <WebhooksView />
      </main>
    </>
  );
}
