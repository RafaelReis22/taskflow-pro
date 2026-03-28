"use client";

import dynamic from "next/dynamic";
import { Spinner } from "@/components/ui/spinner";

// @dnd-kit usa APIs do browser (DragEvent, pointer events) — não pode rodar no SSR
const KanbanBoardClient = dynamic(
  () => import("./KanbanBoardClient").then((m) => m.KanbanBoardClient),
  {
    ssr: false,
    loading: () => (
      <div className="flex h-full items-center justify-center">
        <Spinner size="lg" />
      </div>
    ),
  }
);

export function KanbanBoard({ projectId }: { projectId: string }) {
  return <KanbanBoardClient projectId={projectId} />;
}
