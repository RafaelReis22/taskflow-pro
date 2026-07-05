import { savePendingInvite, takePendingInvite } from "@/lib/pendingInvite";

describe("pendingInvite", () => {
  beforeEach(() => localStorage.clear());

  it("retorna null quando não há convite pendente salvo", () => {
    expect(takePendingInvite()).toBeNull();
  });

  it("recupera o token salvo", () => {
    savePendingInvite("abc123");
    expect(takePendingInvite()).toBe("abc123");
  });

  it("remove o token depois de recuperado — não pode reaproveitar", () => {
    savePendingInvite("abc123");
    takePendingInvite();
    expect(takePendingInvite()).toBeNull();
  });
});
