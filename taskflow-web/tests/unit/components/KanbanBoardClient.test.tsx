import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { KanbanBoardClient } from "@/components/tasks/KanbanBoardClient";
import { ActivityPanelProvider } from "@/components/project/ActivityPanelContext";
import { apiClient } from "@/lib/api/axios";
import type { Task } from "@/lib/types";

jest.mock("@dnd-kit/core", () => ({
  DndContext: ({ children }: { children: React.ReactNode }) => <>{children}</>,
  DragOverlay: ({ children }: { children: React.ReactNode }) => <>{children ?? null}</>,
  PointerSensor: jest.fn(),
  useSensor: jest.fn(),
  useSensors: jest.fn(() => []),
  closestCorners: jest.fn(),
  useDroppable: () => ({ setNodeRef: jest.fn(), isOver: false }),
}));

jest.mock("@dnd-kit/sortable", () => ({
  SortableContext: ({ children }: { children: React.ReactNode }) => <>{children}</>,
  verticalListSortingStrategy: {},
  useSortable: () => ({
    attributes: {},
    listeners: {},
    setNodeRef: jest.fn(),
    transform: null,
    transition: null,
    isDragging: false,
  }),
}));

jest.mock("@/hooks/useCurrentUser", () => ({
  useCurrentUser: () => ({
    user: { id: "u1", name: "Test User", organizationId: "org-1", role: "MEMBER" },
    isLoading: false,
  }),
}));

// KanbanBoardClient só habilita a query de tasks quando há uma org atual no
// store (enabled: !!orgId) — sem esse mock, orgId fica undefined e a query
// nunca roda, então o board renderiza sempre vazio e o mock de apiClient.get
// é ignorado.
jest.mock("@/store/org", () => ({
  useOrgStore: (selector: (state: { currentOrg: { id: string } }) => unknown) =>
    selector({ currentOrg: { id: "org-1" } }),
}));

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn(), post: jest.fn(), patch: jest.fn() },
}));

jest.mock("sonner", () => ({ toast: { success: jest.fn(), error: jest.fn() } }));

const mockGet = apiClient.get as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return (
    <QueryClientProvider client={qc}>
      <ActivityPanelProvider>{children}</ActivityPanelProvider>
    </QueryClientProvider>
  );
}

const tarefaTodo: Task = {
  id: "t1",
  title: "Tarefa A fazer",
  description: null,
  status: "TODO",
  priority: "MEDIUM",
  assigneeId: null,
  projectId: "proj-1",
  organizationId: "org-1",
  dueDate: null,
  position: 0,
  createdAt: "2026-01-01T12:00:00Z",
  updatedAt: "2026-01-01T12:00:00Z",
  assignee: null,
};

const tarefaDone: Task = {
  ...tarefaTodo,
  id: "t2",
  title: "Tarefa Concluída",
  status: "DONE",
};

describe("KanbanBoardClient", () => {
  beforeEach(() => jest.clearAllMocks());

  it("não exibe colunas enquanto carrega", () => {
    mockGet.mockReturnValue(new Promise(() => {}));
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });
    expect(screen.queryByText("A fazer")).not.toBeInTheDocument();
  });

  it("exibe as 4 colunas do kanban após carregar", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    await waitFor(() => {
      expect(screen.getByText("A fazer")).toBeInTheDocument();
      expect(screen.getByText("Em andamento")).toBeInTheDocument();
      expect(screen.getByText("Em revisão")).toBeInTheDocument();
      expect(screen.getByText("Concluído")).toBeInTheDocument();
    });
  });

  it("exibe tarefa na coluna correspondente", async () => {
    mockGet.mockResolvedValue({ data: { data: [tarefaTodo] } });
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    expect(await screen.findByText("Tarefa A fazer")).toBeInTheDocument();
  });

  it("conta corretamente as tarefas por coluna", async () => {
    mockGet.mockResolvedValue({ data: { data: [tarefaTodo, tarefaDone] } });
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    await screen.findByText("Tarefa A fazer");
    // Cada coluna exibe a contagem — 1 em TODO, 1 em DONE
    const badges = screen.getAllByText("1");
    expect(badges.length).toBeGreaterThanOrEqual(2);
  });

  it("exibe botão Adicionar em cada coluna", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    await screen.findByText("A fazer");
    const botoes = screen.getAllByRole("button", { name: /adicionar tarefa em/i });
    expect(botoes).toHaveLength(4);
  });

  it("mostra o progresso do projeto", async () => {
    mockGet.mockResolvedValue({ data: { data: [tarefaTodo, tarefaDone] } });
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    expect(await screen.findByText("1 de 2 concluídas")).toBeInTheDocument();
  });

  it("abre o painel de detalhe ao clicar no cartão e fecha pelo botão", async () => {
    mockGet.mockImplementation((url: string) =>
      Promise.resolve({ data: { data: url.endsWith("/tasks") ? [tarefaTodo] : [] } })
    );
    render(<KanbanBoardClient projectId="proj-1" />, { wrapper });

    await userEvent.click(await screen.findByRole("article", { name: "Tarefa A fazer" }));
    const painel = await screen.findByRole("complementary", { name: "Detalhes da tarefa" });
    expect(painel).toHaveTextContent("Sem responsável");

    await userEvent.click(screen.getByRole("button", { name: "Fechar detalhes" }));
    expect(screen.queryByRole("complementary", { name: "Detalhes da tarefa" })).not.toBeInTheDocument();
  });
});
