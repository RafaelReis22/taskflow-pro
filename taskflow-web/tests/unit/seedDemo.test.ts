const { buildSeedPlan } = require("../../scripts/seed-demo.js");

describe("buildSeedPlan", () => {
  it("retorna valores padrão quando chamado sem overrides", () => {
    const plan = buildSeedPlan();

    expect(plan.user.email).toBe("demo@taskflowpro.com.br");
    expect(plan.user.password).toBe("DemoPass123!");
    expect(plan.organization.name).toBe("Taskflow Pro Demo");
    expect(plan.project.name).toBe("Lançamento SaaS");
    expect(plan.tasks[0].title.toLowerCase()).toContain("onboarding");
  });

  it("permite sobrescrever organização e usuário via overrides aninhados", () => {
    const plan = buildSeedPlan({
      user: { email: "outro@example.com", password: "Senha@123" },
      organization: { name: "Acme Labs" },
    });

    expect(plan.user.email).toBe("outro@example.com");
    expect(plan.organization.name).toBe("Acme Labs");
    expect(plan.project.name).toBe("Lançamento SaaS");
  });
});
