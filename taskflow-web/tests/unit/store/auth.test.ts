import { useAuthStore } from "@/store/auth";

beforeEach(() => {
  useAuthStore.setState({ user: null, hydrated: false });
});

const mockUser = {
  id: "1",
  email: "test@example.com",
  name: "Test User",
  avatarUrl: null,
  role: "MEMBER" as const,
  organizationId: "org-1",
  createdAt: new Date().toISOString(),
};

describe("useAuthStore", () => {
  it("inicia sem usuário e não hidratado", () => {
    const state = useAuthStore.getState();
    expect(state.user).toBeNull();
    expect(state.hydrated).toBe(false);
  });

  it("define usuário via setUser", () => {
    useAuthStore.getState().setUser(mockUser);
    expect(useAuthStore.getState().user).toEqual(mockUser);
  });

  it("marca como hidratado via setHydrated", () => {
    useAuthStore.getState().setHydrated();
    expect(useAuthStore.getState().hydrated).toBe(true);
  });

  it("limpa usuário com setUser(null)", () => {
    useAuthStore.getState().setUser(mockUser);
    useAuthStore.getState().setUser(null);
    expect(useAuthStore.getState().user).toBeNull();
  });
});
