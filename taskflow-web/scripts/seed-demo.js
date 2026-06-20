const fs = require("fs");
const path = require("path");

function buildSeedPlan(overrides = {}) {
  const defaults = {
    user: {
      email: "demo@taskflowpro.com.br",
      password: "DemoPass123!",
      fullName: "Demo User",
    },
    organization: {
      name: "Taskflow Pro Demo",
      slug: "taskflow-pro-demo",
    },
    project: {
      name: "Lançamento SaaS",
      slug: "lancamento-saas",
      description: "Projeto demo para validar onboarding e fluxo comercial",
    },
    tasks: [
      { title: "Definir onboarding inicial", status: "todo" },
      { title: "Enviar proposta comercial", status: "in_progress" },
      { title: "Revisar métricas de ativação", status: "done" },
    ],
  };

  return {
    ...defaults,
    ...overrides,
    user: { ...defaults.user, ...(overrides.user || {}) },
    organization: { ...defaults.organization, ...(overrides.organization || {}) },
    project: { ...defaults.project, ...(overrides.project || {}) },
    tasks: overrides.tasks || defaults.tasks,
  };
}

function writeSeedPlan(plan, outputPath = path.join(process.cwd(), "seed-demo-plan.json")) {
  fs.writeFileSync(outputPath, JSON.stringify(plan, null, 2));
  return outputPath;
}

module.exports = {
  buildSeedPlan,
  writeSeedPlan,
};
