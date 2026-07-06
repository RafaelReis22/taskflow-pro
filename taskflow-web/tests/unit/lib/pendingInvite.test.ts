import { savePendingInvite, takePendingInvite } from "@/lib/pendingInvite";

describe("pendingInvite", () => {
  beforeEach(() => localStorage.clear());

  it("retorna null quando não há convite pendente salvo", () => {
    expect(takePendingInvite()).toBeNull();
  });

  it("recupera o convite por e-mail salvo", () => {
    savePendingInvite("invite", "abc123");
    expect(takePendingInvite()).toEqual({ kind: "invite", token: "abc123" });
  });

  it("recupera o link geral salvo", () => {
    savePendingInvite("join", "xyz789");
    expect(takePendingInvite()).toEqual({ kind: "join", token: "xyz789" });
  });

  it("remove o convite depois de recuperado — não pode reaproveitar", () => {
    savePendingInvite("invite", "abc123");
    takePendingInvite();
    expect(takePendingInvite()).toBeNull();
  });
});
