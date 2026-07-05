import { cn, truncate, initials, getErrorMessage, formatBytes } from "@/lib/utils";

describe("cn", () => {
  it("combina classes Tailwind sem conflito", () => {
    expect(cn("px-2 py-1", "px-4")).toBe("py-1 px-4");
  });

  it("descarta falsy values", () => {
    expect(cn("base", false && "condicional", "outro")).toBe("base outro");
  });
});

describe("truncate", () => {
  it("retorna texto original se dentro do limite", () => {
    expect(truncate("oi", 10)).toBe("oi");
  });

  it("trunca e adiciona reticências", () => {
    expect(truncate("texto longo aqui", 10)).toBe("texto long…");
  });

  it("trunca exatamente no limite", () => {
    expect(truncate("abcde", 5)).toBe("abcde");
  });
});

describe("formatBytes", () => {
  it("mantém bytes abaixo de 1 KB sem casas decimais", () => {
    expect(formatBytes(512)).toBe("512 B");
  });

  it("converte para KB com uma casa decimal quando abaixo de 10", () => {
    expect(formatBytes(1536)).toBe("1.5 KB");
  });

  it("converte para MB sem casas decimais quando acima de 10", () => {
    expect(formatBytes(50 * 1024 * 1024)).toBe("50 MB");
  });
});

describe("initials", () => {
  it("extrai iniciais do nome", () => {
    expect(initials("Ana Silva")).toBe("AS");
  });

  it("usa só duas palavras", () => {
    expect(initials("Carlos Eduardo Santos")).toBe("CE");
  });

  it("funciona com nome único", () => {
    expect(initials("Rafael")).toBe("R");
  });
});

describe("getErrorMessage", () => {
  it("extrai mensagem de Error", () => {
    expect(getErrorMessage(new Error("falha"))).toBe("falha");
  });

  it("extrai mensagem de objeto genérico", () => {
    expect(getErrorMessage({ message: "erro de api" })).toBe("erro de api");
  });

  it("retorna mensagem padrão para desconhecido", () => {
    expect(getErrorMessage(null)).toBe("Ocorreu um erro inesperado");
    expect(getErrorMessage(42)).toBe("Ocorreu um erro inesperado");
  });
});
