import { render, screen, within } from "@testing-library/react";
import { Sidebar } from "@/components/layout/Sidebar";
import { useMembers, useProjects, useSubscription } from "@/hooks/useOrgData";

jest.mock("next/navigation", () => ({
  usePathname: () => "/dashboard/projects/p1",
  useRouter: () => ({ push: jest.fn(), refresh: jest.fn() }),
}));

jest.mock("@/hooks/useCurrentUser", () => ({
  useCurrentUser: () => ({ user: { name: "Rafael Reis", email: "rafael@example.com", avatarUrl: null } }),
}));

jest.mock("@/store/auth", () => ({
  useAuthStore: (selector: (s: { user: { role: string } }) => unknown) => selector({ user: { role: "MEMBER" } }),
}));

jest.mock("@/hooks/useNotificationPolling", () => ({
  useNotificationStore: (selector: (s: { unreadCount: number }) => unknown) => selector({ unreadCount: 3 }),
  useNotificationPolling: jest.fn(),
}));

jest.mock("@/hooks/useOrgData", () => ({
  useProjects: jest.fn(),
  useMembers: jest.fn(),
  useSubscription: jest.fn(),
}));

jest.mock("@/lib/api/axios", () => ({ apiClient: { post: jest.fn() } }));

const projetos = [
  { id: "p1", name: "Lançamento do app v2", status: "ACTIVE" },
  { id: "p2", name: "Site institucional", status: "ACTIVE" },
  { id: "p3", name: "Projeto antigo", status: "ARCHIVED" },
];

function mockDados({ plano = true }: { plano?: boolean } = {}) {
  (useProjects as jest.Mock).mockReturnValue({ data: projetos });
  (useMembers as jest.Mock).mockReturnValue({ data: plano ? new Array(8).fill({}) : undefined });
  (useSubscription as jest.Mock).mockReturnValue({
    data: plano ? { planDisplayName: "Pro", maxMembers: 15 } : undefined,
  });
}

describe("Sidebar", () => {
  it("lista os projetos ativos e marca o aberto", () => {
    mockDados();
    render(<Sidebar />);

    const atual = screen.getByRole("link", { name: "Lançamento do app v2" });
    expect(atual).toHaveAttribute("aria-current", "page");
    expect(screen.getByRole("link", { name: "Site institucional" })).toBeInTheDocument();
    expect(screen.queryByText("Projeto antigo")).not.toBeInTheDocument();
  });

  it("mostra o plano e o uso de membros", () => {
    mockDados();
    render(<Sidebar />);

    const card = screen.getByRole("link", { name: /Plano Pro/ });
    expect(within(card).getByText("8 de 15 membros")).toBeInTheDocument();
    expect(card).toHaveAttribute("href", "/dashboard/billing");
  });

  it("não mostra o card do plano sem dados de assinatura", () => {
    mockDados({ plano: false });
    render(<Sidebar />);

    expect(screen.queryByText(/Plano /)).not.toBeInTheDocument();
  });

  it("esconde itens só de dono para membros comuns", () => {
    mockDados();
    render(<Sidebar />);

    expect(screen.getByRole("link", { name: "Membros" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "SSO" })).not.toBeInTheDocument();
  });

  it("mostra a contagem de notificações não lidas", () => {
    mockDados();
    render(<Sidebar />);

    expect(screen.getByLabelText("3 não lidas")).toBeInTheDocument();
  });
});
