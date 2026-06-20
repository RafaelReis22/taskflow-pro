const { buildSeedPlan } = require("../../scripts/seed-demo.js");

describe("buildSeedPlan", () => {
  it("creates a stable demo plan with organization, project and task defaults", () => {
    const plan = buildSeedPlan({
      email: "demo@taskflowpro.com.br",
      password: "DemoPass123!",
      organizationName: "Acme Labs",
      projectName: "Lançamento SaaS",
    });

    expect(plan.user.email).toBe("demo@taskflowpro.com.br");
    expect(plan.user.password).toBe("DemoPass123!");
    expect(plan.organization.name).toBe("Acme Labs");
    expect(plan.project.name).toBe("Lançamento SaaS");
    expect(plan.tasks[0].title).toContain("Onboarding");
  });
});
