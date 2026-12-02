"use client";

import Link from "next/link";
import { useProjects } from "@/hooks/useOrgData";

/** "Projetos / Nome do projeto" acima do título do quadro. Usa a mesma
 * query da lateral, então não faz requisição a mais. */
export function ProjectBreadcrumb({ projectId }: { projectId: string }) {
  const { data: projects } = useProjects();
  const name = projects?.find((p) => p.id === projectId)?.name;

  return (
    <nav aria-label="Caminho">
      <Link href="/dashboard/projects" className="hover:text-[var(--color-text)] hover:underline">
        Projetos
      </Link>
      {name && (
        <>
          <span aria-hidden="true"> / </span>
          <span aria-current="page">{name}</span>
        </>
      )}
    </nav>
  );
}
