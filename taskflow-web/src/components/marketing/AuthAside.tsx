"use client";

import { usePathname } from "next/navigation";
import { TaskCardBody, TASK_CARD_SURFACE } from "@/components/tasks/TaskCardBody";
import { cn } from "@/lib/utils";
import { sampleTasks } from "./sampleBoard";

const HEADINGS: { prefix: string; text: string }[] = [
  { prefix: "/auth/login", text: "O que mudou desde o seu último acesso." },
  { prefix: "/auth/register", text: "Seu primeiro quadro em 2 minutos." },
];
const DEFAULT_HEADING = "Projetos viram resultado.";

// Um urgente atrasado, um concluído e um em revisão: mostra de relance o
// que o quadro destaca.
const SHOWN = ["Tela de checkout com Pix", "Configurar alertas no Grafana", "Novo fluxo de convite por link"];
const OFFSETS = ["ml-0", "ml-7", "ml-14"];

/** Painel roxo do lado direito das telas de autenticação (some no mobile). */
export function AuthAside() {
  const pathname = usePathname();
  const heading = HEADINGS.find((h) => pathname.startsWith(h.prefix))?.text ?? DEFAULT_HEADING;
  const tasks = sampleTasks().filter((t) => SHOWN.includes(t.title));
  tasks.sort((a, b) => SHOWN.indexOf(a.title) - SHOWN.indexOf(b.title));

  return (
    <aside
      className="hidden flex-col justify-center gap-4 bg-[var(--color-band)] px-16 text-white lg:flex"
      aria-label="Exemplo do quadro"
    >
      <p className="mb-2 max-w-[16ch] text-4xl font-bold leading-tight tracking-tight">{heading}</p>
      <div aria-hidden="true" className="flex max-w-md flex-col gap-4">
        {tasks.map((task, i) => (
          <div key={task.id} className={cn(TASK_CARD_SURFACE, "border-transparent", OFFSETS[i])}>
            <TaskCardBody task={task} />
          </div>
        ))}
      </div>
    </aside>
  );
}
