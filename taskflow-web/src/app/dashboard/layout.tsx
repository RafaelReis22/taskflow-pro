import { Sidebar } from "@/components/layout/Sidebar";
import { UpgradeModalProvider } from "@/components/ui/UpgradePlanModal";
import { SearchModal } from "@/components/search/SearchModal";

export default function DashboardLayout({ children }: { children: React.ReactNode }) {
  return (
    <UpgradeModalProvider>
      <div className="flex h-svh overflow-hidden bg-[var(--color-surface)]">
        <Sidebar />
        <div className="flex flex-1 flex-col overflow-hidden">
          {children}
        </div>
      </div>
      <SearchModal />
    </UpgradeModalProvider>
  );
}
