import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { TaskAttachments } from "@/components/tasks/TaskAttachments";
import { apiClient } from "@/lib/api/axios";

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn(), post: jest.fn(), delete: jest.fn() },
}));

jest.mock("sonner", () => ({ toast: { success: jest.fn(), error: jest.fn() } }));

const mockGet = apiClient.get as jest.Mock;
const mockPost = apiClient.post as jest.Mock;
const mockDelete = apiClient.delete as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={qc}>{children}</QueryClientProvider>;
}

const defaultProps = { orgId: "org-1", taskId: "task-1" };

describe("TaskAttachments", () => {
  beforeEach(() => jest.clearAllMocks());

  it("mostra estado vazio quando não há anexos", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<TaskAttachments {...defaultProps} />, { wrapper });

    expect(await screen.findByText(/nenhum anexo ainda/i)).toBeInTheDocument();
  });

  it("lista anexos existentes com nome e tamanho", async () => {
    mockGet.mockResolvedValue({
      data: {
        data: [
          {
            id: "att-1",
            originalName: "relatorio.pdf",
            mimeType: "application/pdf",
            sizeBytes: 2048,
            uploadedBy: "user-1",
            createdAt: new Date().toISOString(),
          },
        ],
      },
    });

    render(<TaskAttachments {...defaultProps} />, { wrapper });

    expect(await screen.findByText("relatorio.pdf")).toBeInTheDocument();
    expect(screen.getByText(/2\.0 KB/)).toBeInTheDocument();
  });

  it("envia upload sem fixar Content-Type — precisa deixar o axios computar o boundary do multipart", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    mockPost.mockResolvedValue({ data: { data: {} } });

    render(<TaskAttachments {...defaultProps} />, { wrapper });
    await screen.findByText(/nenhum anexo ainda/i);

    const file = new File(["conteudo"], "doc.pdf", { type: "application/pdf" });
    const input = document.querySelector('input[type="file"]') as HTMLInputElement;
    const user = userEvent.setup();
    await user.upload(input, file);

    await waitFor(() => expect(mockPost).toHaveBeenCalledTimes(1));
    const [, , config] = mockPost.mock.calls[0];
    expect(config.headers["Content-Type"]).toBeUndefined();
  });

  it("remove anexo após confirmação", async () => {
    mockGet.mockResolvedValue({
      data: {
        data: [
          {
            id: "att-1",
            originalName: "relatorio.pdf",
            mimeType: "application/pdf",
            sizeBytes: 2048,
            uploadedBy: "user-1",
            createdAt: new Date().toISOString(),
          },
        ],
      },
    });
    mockDelete.mockResolvedValue({});

    const user = userEvent.setup();
    render(<TaskAttachments {...defaultProps} />, { wrapper });

    await screen.findByText("relatorio.pdf");
    await user.click(screen.getByLabelText(/remover relatorio\.pdf/i));
    await user.click(screen.getByRole("button", { name: /^remover$/i }));

    await waitFor(() =>
      expect(mockDelete).toHaveBeenCalledWith("/organizations/org-1/attachments/TASK/task-1/att-1")
    );
  });
});
