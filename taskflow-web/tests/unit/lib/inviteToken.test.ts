import { extractInviteToken } from "@/lib/inviteToken";

describe("extractInviteToken", () => {
  it("extrai o token de um link completo colado", () => {
    expect(extractInviteToken("http://localhost:3000/invite/abcDEF123_-xyz")).toBe(
      "abcDEF123_-xyz"
    );
  });

  it("extrai o token de um link com barra final removida corretamente", () => {
    expect(extractInviteToken("https://app.taskflowpro.com/invite/tok1234567890123")).toBe(
      "tok1234567890123"
    );
  });

  it("aceita um token colado sozinho, sem link", () => {
    expect(extractInviteToken("tok1234567890123")).toBe("tok1234567890123");
  });

  it("retorna null para texto vazio", () => {
    expect(extractInviteToken("   ")).toBeNull();
  });

  it("retorna null para texto curto demais pra ser um token", () => {
    expect(extractInviteToken("abc")).toBeNull();
  });
});
