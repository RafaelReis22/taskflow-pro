import { extractInviteToken } from "@/lib/inviteToken";

describe("extractInviteToken", () => {
  it("extrai o token de um link de convite por e-mail", () => {
    expect(extractInviteToken("http://localhost:3000/invite/abcDEF123_-xyz")).toEqual({
      kind: "invite",
      token: "abcDEF123_-xyz",
    });
  });

  it("extrai o token de um link geral da organização", () => {
    expect(extractInviteToken("http://localhost:3000/join/abcDEF123_-xyz")).toEqual({
      kind: "join",
      token: "abcDEF123_-xyz",
    });
  });

  it("extrai o token de um link com domínio diferente", () => {
    expect(extractInviteToken("https://app.taskflowpro.com/invite/tok1234567890123")).toEqual({
      kind: "invite",
      token: "tok1234567890123",
    });
  });

  it("aceita um token colado sozinho, sem link, assumindo convite por e-mail", () => {
    expect(extractInviteToken("tok1234567890123")).toEqual({
      kind: "invite",
      token: "tok1234567890123",
    });
  });

  it("retorna null para texto vazio", () => {
    expect(extractInviteToken("   ")).toBeNull();
  });

  it("retorna null para texto curto demais pra ser um token", () => {
    expect(extractInviteToken("abc")).toBeNull();
  });
});
