import { CalendarView } from "@/components/calendar/CalendarView";
import { Topbar } from "@/components/layout/Topbar";

export default function CalendarPage() {
  return (
    <>
      <Topbar title="Calendário" />
      <main className="flex-1 overflow-y-auto p-6">
        <CalendarView />
      </main>
    </>
  );
}
