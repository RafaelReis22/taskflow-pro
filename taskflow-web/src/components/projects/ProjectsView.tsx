"use client";

import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { Plus, FolderKanban, MoreHorizontal, Archive } from "lucide-react";
import { toast } from "sonner";
import Link from "next/link";
import { Card, CardContent } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { ProjectStatusBadge } from "@/components/ui/badge";
import { Dialog, DialogContent, DialogTrigger } from "@/components/ui/dialog";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Spinner } from "@/components/ui/spinner";
import { apiClient } from "@/lib/api/axios";
import { useOrgStore } from "@/store/org";
import { getErrorMessage, formatDate, slugify } from "@/lib/utils";
import type { Project } from "@/lib/types";

const createSchema = z.object({
  name: z.string().min(2, "Nome muito curto").max(100),
  description: z.string().max(500).optional(),
});
type CreateForm = z.infer<typeof createSchema>;

export function ProjectsView() {
  const orgId = useOrgStore((s) => s.currentOrg?.id);
  const qc = useQueryClient();
  const [open, setOpen] = useState(false);

  const { data, isLoading } = useQuery({
    queryKey: ["projects", orgId],
    queryFn: async () => {
      const res = await apiClient.get<{ data: Project[] }>(
        `/organizations/${orgId}/projects`
      );
      return res.data.data;
    },
    enabled: !!orgId,
  });

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<CreateForm>({ resolver: zodResolver(createSchema) });

  const createMutation = useMutation({
    mutationFn: async (body: CreateForm) => {
      const slug = slugify(body.name) || `projeto-${Date.now()}`;
      const res = await apiClient.post<Project>(
        `/organizations/${orgId}/projects`,
        { ...body, slug, visibility: "PRIVATE" }
      );
      return res.data;
    },
    onSuccess: () => {
      toast.success("Projeto criado com sucesso");
      qc.invalidateQueries({ queryKey: ["projects", orgId] });
      setOpen(false);
      reset();
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  const archiveMutation = useMutation({
    mutationFn: async (projectId: string) => {
      // Não existe campo "status" em UpdateProjectRequest — setar via PUT
      // genérico seria ignorado silenciosamente (unknown property).
      // Arquivar é uma ação dedicada, sem corpo.
      await apiClient.post(`/organizations/${orgId}/projects/${projectId}/archive`);
    },
    onSuccess: () => {
      toast.success("Projeto arquivado");
      qc.invalidateQueries({ queryKey: ["projects", orgId] });
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  });

  async function onSubmit(data: CreateForm) {
    await createMutation.mutateAsync(data);
  }

  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" />
      </div>
    );
  }

  return (
    <div className="space-y-6 max-w-5xl">
      <div className="relative flex items-center justify-between overflow-hidden rounded-2xl border border-[var(--color-border)] bg-[var(--color-surface)] px-6 py-7">
        <div
          className="pointer-events-none absolute -right-16 -top-20 h-56 w-56 rounded-full opacity-40 blur-3xl"
          style={{ background: "radial-gradient(circle, color-mix(in oklch, var(--color-accent) 35%, transparent), transparent 70%)" }}
          aria-hidden="true"
        />
        <div className="bg-grain pointer-events-none absolute inset-0 opacity-[0.05] mix-blend-overlay" aria-hidden="true" />
        <div className="relative">
          <h2 className="text-xl font-bold text-[var(--color-text)]">Projetos</h2>
          <p className="text-sm text-[var(--color-text-muted)]">
            {data?.length ?? 0} projeto{data?.length !== 1 ? "s" : ""}
          </p>
        </div>
        <Dialog open={open} onOpenChange={setOpen}>
          <DialogTrigger asChild>
            <Button size="sm" className="relative">
              <Plus className="size-4" aria-hidden="true" />
              Novo projeto
            </Button>
          </DialogTrigger>
          <DialogContent title="Novo projeto" description="Crie um projeto para organizar as tarefas da sua equipe.">
            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              <div className="space-y-1.5">
                <Label htmlFor="proj-name" required>
                  Nome
                </Label>
                <Input
                  id="proj-name"
                  placeholder="Ex: Lançamento v2.0"
                  error={errors.name?.message}
                  {...register("name")}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="proj-description">Descrição</Label>
                <Textarea
                  id="proj-description"
                  placeholder="Objetivo do projeto..."
                  {...register("description")}
                />
              </div>
              <div className="flex gap-2 justify-end pt-2">
                <Button type="button" variant="ghost" onClick={() => setOpen(false)}>
                  Cancelar
                </Button>
                <Button type="submit" loading={isSubmitting}>
                  Criar projeto
                </Button>
              </div>
            </form>
          </DialogContent>
        </Dialog>
      </div>

      {data?.length === 0 ? (
        <div className="flex flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[var(--color-border)] py-20 text-center">
          <FolderKanban className="size-10 text-[var(--color-text-muted)] mb-4" aria-hidden="true" />
          <h3 className="text-base font-semibold text-[var(--color-text)]">
            Nenhum projeto ainda
          </h3>
          <p className="mt-1 text-sm text-[var(--color-text-muted)]">
            Crie seu primeiro projeto para começar.
          </p>
          <Button className="mt-6" size="sm" onClick={() => setOpen(true)}>
            <Plus className="size-4" /> Novo projeto
          </Button>
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {data?.map((project) => (
            <Card
              key={project.id}
              elevated
              className="group relative overflow-hidden transition-all duration-300 hover:-translate-y-0.5 hover:shadow-lg"
            >
              <div
                className="pointer-events-none absolute -right-8 -top-8 h-28 w-28 rounded-full opacity-0 blur-2xl transition-opacity duration-300 group-hover:opacity-30"
                style={{ background: "var(--color-accent)" }}
                aria-hidden="true"
              />
              <CardContent className="relative p-5">
                <div className="flex items-start justify-between gap-2">
                  <Link
                    href={`/dashboard/projects/${project.id}`}
                    className="flex-1 min-w-0"
                  >
                    <div className="flex items-center gap-2.5 mb-3">
                      <div className="size-9 rounded-xl bg-[var(--color-accent)]/10 flex items-center justify-center shrink-0">
                        <FolderKanban className="size-4 text-[var(--color-accent)]" aria-hidden="true" />
                      </div>
                      <div className="min-w-0">
                        <h3 className="font-semibold text-[var(--color-text)] truncate text-sm group-hover:text-[var(--color-accent)] transition-colors">
                          {project.name}
                        </h3>
                        <p className="text-xs text-[var(--color-text-muted)]">
                          Criado em {formatDate(project.createdAt)}
                        </p>
                      </div>
                    </div>
                    {project.description && (
                      <p className="text-xs text-[var(--color-text-muted)] line-clamp-2 mb-3">
                        {project.description}
                      </p>
                    )}
                    <div className="flex items-center gap-2">
                      <ProjectStatusBadge status={project.status} />
                      <span className="text-xs text-[var(--color-text-muted)]">
                        {project.taskCount} tarefa{project.taskCount !== 1 ? "s" : ""}
                      </span>
                    </div>
                  </Link>
                  <DropdownMenu>
                    <DropdownMenuTrigger asChild>
                      <button
                        className="p-1 rounded-md text-[var(--color-text-muted)] hover:bg-[var(--color-surface-raised)] hover:text-[var(--color-text)] transition-colors"
                        aria-label="Mais opções"
                      >
                        <MoreHorizontal className="size-4" />
                      </button>
                    </DropdownMenuTrigger>
                    <DropdownMenuContent align="end">
                      <DropdownMenuItem
                        onClick={() => archiveMutation.mutate(project.id)}
                      >
                        <Archive className="size-4" />
                        Arquivar
                      </DropdownMenuItem>
                    </DropdownMenuContent>
                  </DropdownMenu>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
