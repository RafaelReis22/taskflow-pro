import { Topbar } from "@/components/layout/Topbar";
import { ProfileView } from "@/components/profile/ProfileView";

export const metadata = { title: "Meu perfil — TaskFlow Pro" };

export default function ProfilePage() {
  return (
    <>
      <Topbar title="Meu perfil" />
      <main className="flex-1 overflow-y-auto p-6">
        <ProfileView />
      </main>
    </>
  );
}
