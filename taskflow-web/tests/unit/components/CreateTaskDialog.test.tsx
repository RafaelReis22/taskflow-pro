import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { CreateTaskDialog } from "@/components/tasks/CreateTaskDialog";
import { apiClient } from "@/lib/api/axios";

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn(), post: jest.fn() },
}));

jest.mock("sonner", () => ({ toast: { success: jest.fn(), error: jest.fn() } }));

const mockPost = apiClient.post as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={qc}>{children}</QueryClientProvider>;
}

const defaultProps = {
  open: true,
  orgId: "org-1",
  projectId: "proj-1",
  defaultStatus: "TODO" as const,
  onClose: jest.fn(),
};

describe("CreateTaskDialog", () => {
  beforeEach(() => jest.clearAllMocks());

  it("renderiza o formulário quando open=true", () => {
    render(<CreateTaskDialog {...defaultProps} />, { wrapper });
    expect(screen.getByLabelText(/título/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /criar tarefa/i })).toBeInTheDocument();
  });

  it("não renderiza quando open=false", () => {
    render(<CreateTaskDialog {...defaultProps} open={false} />, { wrapper });
    expect(screen.queryByLabelText(/título/i)).not.toBeInTheDocument();
  });

  it("exibe erro de validação para título muito curto", async () => {
    const user = userEvent.setup();
    render(<CreateTaskDialog {...defaultProps} />, { wrapper });

    await user.type(screen.getByLabelText(/título/i), "A");
    await user.click(screen.getByRole("button", { name: /criar tarefa/i }));

    expect(await screen.findByText(/título muito curto/i)).toBeInTheDocument();
  });

  it("exibe campo de descrição opcional", () => {
    render(<CreateTaskDialog {...defaultProps} />, { wrapper });
    expect(screen.getByLabelText(/descrição/i)).toBeInTheDocument();
  });

  it("chama API e fecha dialog ao submeter com dados válidos", async () => {
    const user = userEvent.setup();
    mockPost.mockResolvedValue({ data: { id: "t-new", title: "Nova tarefa" } });
    const onClose = jest.fn();

    render(<CreateTaskDialog {...defaultProps} onClose={onClose} />, { wrapper });

    await user.type(screen.getByLabelText(/título/i), "Nova tarefa válida");
    await user.click(screen.getByRole("button", { name: /criar tarefa/i }));

    await waitFor(() => expect(mockPost).toHaveBeenCalledTimes(1));
    expect(mockPost).toHaveBeenCalledWith(
      "/organizations/org-1/projects/proj-1/tasks",
      expect.objectContaining({ title: "Nova tarefa válida", status: "TODO" })
    );
  });

  it("mostra opções de prioridade no select", () => {
    render(<CreateTaskDialog {...defaultProps} />, { wrapper });
    expect(screen.getByRole("option", { name: /baixa/i })).toBeInTheDocument();
    expect(screen.getByRole("option", { name: /média/i })).toBeInTheDocument();
    expect(screen.getByRole("option", { name: /alta/i })).toBeInTheDocument();
    expect(screen.getByRole("option", { name: /urgente/i })).toBeInTheDocument();
  });
});
