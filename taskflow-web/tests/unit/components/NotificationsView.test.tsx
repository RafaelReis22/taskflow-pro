import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { NotificationsView } from "@/components/notifications/NotificationsView";
import { apiClient } from "@/lib/api/axios";
import type { Notification } from "@/lib/types";

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn(), patch: jest.fn() },
}));

jest.mock("sonner", () => ({ toast: { success: jest.fn(), error: jest.fn() } }));

const mockGet = apiClient.get as jest.Mock;
const mockPatch = apiClient.patch as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={qc}>{children}</QueryClientProvider>;
}

const notifLida: Notification = {
  id: "n1",
  type: "TASK_ASSIGNED",
  title: "Notificação lida",
  message: "Tarefa atribuída a você",
  read: true,
  createdAt: "2026-01-10T12:00:00Z",
};

const notifNaoLida: Notification = {
  id: "n2",
  type: "COMMENT_ADDED",
  title: "Notificação não lida",
  message: "Novo comentário na tarefa",
  read: false,
  createdAt: "2026-01-11T12:00:00Z",
};

describe("NotificationsView", () => {
  beforeEach(() => jest.clearAllMocks());

  it("não exibe notificações enquanto carrega", () => {
    mockGet.mockReturnValue(new Promise(() => {}));
    render(<NotificationsView />, { wrapper });
    expect(screen.queryByText("Tarefa atribuída a você")).not.toBeInTheDocument();
  });

  it("exibe lista de notificações após carregar", async () => {
    mockGet.mockResolvedValue({ data: { content: [notifLida, notifNaoLida] } });
    render(<NotificationsView />, { wrapper });

    expect(await screen.findByText("Tarefa atribuída a você")).toBeInTheDocument();
    expect(screen.getByText("Novo comentário na tarefa")).toBeInTheDocument();
  });

  it("exibe contagem de não lidas", async () => {
    mockGet.mockResolvedValue({ data: { content: [notifLida, notifNaoLida] } });
    render(<NotificationsView />, { wrapper });

    expect(await screen.findByText(/1 não lida/i)).toBeInTheDocument();
  });

  it("exibe botão Marcar todas quando há não lidas", async () => {
    mockGet.mockResolvedValue({ data: { content: [notifNaoLida] } });
    render(<NotificationsView />, { wrapper });

    expect(await screen.findByRole("button", { name: /marcar todas/i })).toBeInTheDocument();
  });

  it("não exibe botão Marcar todas quando tudo está lido", async () => {
    mockGet.mockResolvedValue({ data: { content: [notifLida] } });
    render(<NotificationsView />, { wrapper });

    await screen.findByText("Tarefa atribuída a você");
    expect(screen.queryByRole("button", { name: /marcar todas/i })).not.toBeInTheDocument();
  });

  it("exibe mensagem vazia sem notificações", async () => {
    mockGet.mockResolvedValue({ data: { content: [] } });
    render(<NotificationsView />, { wrapper });

    expect(await screen.findByText(/nenhuma notificação/i)).toBeInTheDocument();
  });

  it("chama API patch ao clicar em Marcar todas", async () => {
    const user = userEvent.setup();
    mockGet.mockResolvedValue({ data: { content: [notifNaoLida] } });
    mockPatch.mockResolvedValue({});

    render(<NotificationsView />, { wrapper });

    await user.click(await screen.findByRole("button", { name: /marcar todas/i }));
    await waitFor(() => expect(mockPatch).toHaveBeenCalledWith("/notifications/read-all", {}));
  });
});
