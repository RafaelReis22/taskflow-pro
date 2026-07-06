import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { addMonths, format } from "date-fns";
import { ptBR } from "date-fns/locale";
import { CalendarView } from "@/components/calendar/CalendarView";
import { apiClient } from "@/lib/api/axios";
import type { CalendarTask } from "@/lib/types";

jest.mock("@/store/org", () => ({
  useOrgStore: (selector: (state: { currentOrg: { id: string } }) => unknown) =>
    selector({ currentOrg: { id: "org-1" } }),
}));

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn() },
}));

const mockGet = apiClient.get as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={qc}>{children}</QueryClientProvider>;
}

const hoje = new Date().toISOString().split("T")[0];

const tarefaHoje: CalendarTask = {
  id: "t1",
  title: "Entregar release",
  status: "TODO",
  priority: "HIGH",
  dueDate: hoje,
  projectId: "p1",
  projectName: "Produto",
  assigneeId: "u1",
  assigneeName: "Duda",
};

describe("CalendarView", () => {
  beforeEach(() => jest.clearAllMocks());

  it("exibe o mês e ano atuais no cabeçalho", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<CalendarView />, { wrapper });

    const mesAno = format(new Date(), "MMMM yyyy", { locale: ptBR });
    expect(await screen.findByText(new RegExp(mesAno, "i"))).toBeInTheDocument();
  });

  it("exibe mensagem vazia quando não há tarefas com prazo no mês", async () => {
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<CalendarView />, { wrapper });

    expect(await screen.findByText(/nenhuma tarefa com prazo/i)).toBeInTheDocument();
  });

  it("exibe a tarefa no dia correto do calendário", async () => {
    mockGet.mockResolvedValue({ data: { data: [tarefaHoje] } });
    render(<CalendarView />, { wrapper });

    expect(await screen.findByText("Entregar release")).toBeInTheDocument();
  });

  it("abre painel do dia com detalhes ao clicar no dia com tarefas", async () => {
    const user = userEvent.setup();
    mockGet.mockResolvedValue({ data: { data: [tarefaHoje] } });
    render(<CalendarView />, { wrapper });

    await user.click(await screen.findByText("Entregar release"));

    expect(await screen.findByText(/Produto/)).toBeInTheDocument();
    expect(screen.getByText(/Duda/)).toBeInTheDocument();
  });

  it("navega para o mês seguinte ao clicar em próximo", async () => {
    const user = userEvent.setup();
    mockGet.mockResolvedValue({ data: { data: [] } });
    render(<CalendarView />, { wrapper });

    const mesAtual = format(new Date(), "MMMM yyyy", { locale: ptBR });
    await screen.findByText(new RegExp(mesAtual, "i"));

    await user.click(screen.getByRole("button", { name: /próximo mês/i }));

    const proximoMes = format(addMonths(new Date(), 1), "MMMM yyyy", { locale: ptBR });
    expect(await screen.findByText(new RegExp(proximoMes, "i"))).toBeInTheDocument();
  });
});
