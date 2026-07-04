import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { SettingsView } from "@/components/settings/SettingsView";
import { apiClient } from "@/lib/api/axios";

jest.mock("@/lib/api/axios", () => ({
  apiClient: { get: jest.fn(), patch: jest.fn(), post: jest.fn() },
}));

jest.mock("@/hooks/useCurrentUser", () => ({
  useCurrentUser: () => ({
    user: {
      id: "u1",
      name: "Rafael Reis",
      firstName: "Rafael",
      lastName: "Reis",
      email: "rafael@example.com",
      organizationId: "org-1",
      role: "MEMBER",
      avatarUrl: null,
    },
    isLoading: false,
  }),
}));

jest.mock("@/store/auth", () => ({
  useAuthStore: (selector: (s: { setUser: jest.Mock }) => unknown) =>
    selector({ setUser: jest.fn() }),
}));

jest.mock("sonner", () => ({ toast: { success: jest.fn(), error: jest.fn() } }));

const mockPost = apiClient.post as jest.Mock;

function wrapper({ children }: { children: React.ReactNode }) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={qc}>{children}</QueryClientProvider>;
}

describe("SettingsView", () => {
  beforeEach(() => jest.clearAllMocks());

  it("exibe nome do usuário no campo de perfil", () => {
    render(<SettingsView />, { wrapper });
    expect(screen.getByDisplayValue("Rafael")).toBeInTheDocument();
    expect(screen.getByDisplayValue("Reis")).toBeInTheDocument();
  });

  it("exibe as abas Perfil e Segurança", () => {
    render(<SettingsView />, { wrapper });
    expect(screen.getByRole("tab", { name: /perfil/i })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: /segurança/i })).toBeInTheDocument();
  });

  it("exibe campos de senha ao clicar na aba Segurança", async () => {
    const user = userEvent.setup();
    render(<SettingsView />, { wrapper });

    await user.click(screen.getByRole("tab", { name: /segurança/i }));

    expect(screen.getByLabelText(/senha atual/i)).toBeInTheDocument();
    // "Nova senha" e "Confirmar nova senha" são ambas labeladas com /nova/i
    expect(screen.getAllByLabelText(/nova senha/i).length).toBeGreaterThanOrEqual(1);
  });

  it("exibe erro quando senhas não coincidem", async () => {
    const user = userEvent.setup();
    render(<SettingsView />, { wrapper });

    await user.click(screen.getByRole("tab", { name: /segurança/i }));
    await user.type(screen.getByLabelText(/senha atual/i), "Atual@123");
    await user.type(screen.getAllByLabelText(/nova senha/i)[0], "Nova@1234");
    await user.type(screen.getByLabelText(/confirmar nova senha/i), "Diferente@99");
    await user.click(screen.getByRole("button", { name: /alterar senha/i }));

    expect(await screen.findByText(/senhas não coincidem/i)).toBeInTheDocument();
  });

  it("exibe erro quando nova senha é fraca (menos de 8 chars)", async () => {
    const user = userEvent.setup();
    render(<SettingsView />, { wrapper });

    await user.click(screen.getByRole("tab", { name: /segurança/i }));
    await user.type(screen.getByLabelText(/senha atual/i), "Atual@123");
    await user.type(screen.getAllByLabelText(/nova senha/i)[0], "Curta");
    await user.type(screen.getByLabelText(/confirmar nova senha/i), "Curta");
    await user.click(screen.getByRole("button", { name: /alterar senha/i }));

    expect(await screen.findByText(/mínimo 8 caracteres/i)).toBeInTheDocument();
  });

  it("chama API ao submeter nova senha válida", async () => {
    const user = userEvent.setup();
    mockPost.mockResolvedValue({});
    render(<SettingsView />, { wrapper });

    await user.click(screen.getByRole("tab", { name: /segurança/i }));
    await user.type(screen.getByLabelText(/senha atual/i), "Atual@123");
    await user.type(screen.getAllByLabelText(/nova senha/i)[0], "Nova@1234X");
    await user.type(screen.getByLabelText(/confirmar nova senha/i), "Nova@1234X");
    await user.click(screen.getByRole("button", { name: /alterar senha/i }));

    await waitFor(() =>
      expect(mockPost).toHaveBeenCalledWith(
        "/users/me/password",
        expect.objectContaining({ currentPassword: "Atual@123", newPassword: "Nova@1234X" })
      )
    );
  });
});
