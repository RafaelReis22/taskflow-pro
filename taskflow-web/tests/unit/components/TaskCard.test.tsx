import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { TaskCard } from "@/components/tasks/TaskCard";
import type { Task } from "@/lib/types";

// Evita depender do DndContext — jsdom não suporta arrastar
jest.mock("@dnd-kit/sortable", () => ({
  useSortable: () => ({
    attributes: {},
    listeners: {},
    setNodeRef: jest.fn(),
    transform: null,
    transition: null,
    isDragging: false,
  }),
}));

const baseTask: Task = {
  id: "task-1",
  title: "Implementar autenticação",
  description: null,
  status: "TODO",
  priority: "HIGH",
  assigneeId: null,
  projectId: "proj-1",
  organizationId: "org-1",
  dueDate: null,
  position: 0,
  createdAt: "2026-01-01T00:00:00Z",
  updatedAt: "2026-01-01T00:00:00Z",
  assignee: null,
};

describe("TaskCard", () => {
  it("exibe o título da tarefa", () => {
    render(
      <TaskCard task={baseTask} orgId="org-1" projectId="proj-1" />
    );
    expect(screen.getByText("Implementar autenticação")).toBeInTheDocument();
  });

  it("exibe a prioridade Alta como texto", () => {
    render(
      <TaskCard task={baseTask} orgId="org-1" projectId="proj-1" />
    );
    expect(screen.getByText("Alta")).toBeInTheDocument();
  });

  it("exibe prazo curto quando presente", () => {
    // Usa meio-dia UTC para evitar mudança de dia em fusos negativos
    const task: Task = { ...baseTask, dueDate: "2099-12-31T12:00:00Z" };
    render(<TaskCard task={task} orgId="org-1" projectId="proj-1" />);
    expect(screen.getByLabelText("Prazo 31 dez")).toBeInTheDocument();
  });

  it("marca prazo vencido como atrasado", () => {
    const task: Task = { ...baseTask, dueDate: "2020-01-10T12:00:00Z" };
    render(<TaskCard task={task} orgId="org-1" projectId="proj-1" />);
    expect(screen.getByLabelText("Atrasada, prazo 10 jan")).toBeInTheDocument();
  });

  it("mostra quando não há responsável", () => {
    render(<TaskCard task={baseTask} orgId="org-1" projectId="proj-1" />);
    expect(screen.getByLabelText("Sem responsável")).toBeInTheDocument();
  });

  it("exibe assignee quando presente", () => {
    const task: Task = {
      ...baseTask,
      assignee: { id: "u-1", name: "Ana Silva", avatarUrl: null },
    };
    render(<TaskCard task={task} orgId="org-1" projectId="proj-1" />);
    expect(screen.getByLabelText("Responsável: Ana Silva")).toBeInTheDocument();
  });

  it("chama onOpenDetail ao clicar no card", async () => {
    const onOpenDetail = jest.fn();
    render(
      <TaskCard
        task={baseTask}
        orgId="org-1"
        projectId="proj-1"
        onOpenDetail={onOpenDetail}
      />
    );
    await userEvent.click(screen.getByRole("article"));
    expect(onOpenDetail).toHaveBeenCalledWith(baseTask);
  });

  it("abre o detalhe pelo teclado", async () => {
    const onOpenDetail = jest.fn();
    render(
      <TaskCard task={baseTask} orgId="org-1" projectId="proj-1" onOpenDetail={onOpenDetail} />
    );
    screen.getByRole("article").focus();
    await userEvent.keyboard("{Enter}");
    expect(onOpenDetail).toHaveBeenCalledWith(baseTask);
  });

  it("não chama onOpenDetail quando overlay=true", async () => {
    const onOpenDetail = jest.fn();
    render(
      <TaskCard
        task={baseTask}
        orgId="org-1"
        projectId="proj-1"
        overlay
        onOpenDetail={onOpenDetail}
      />
    );
    await userEvent.click(screen.getByRole("article"));
    expect(onOpenDetail).not.toHaveBeenCalled();
  });
});
