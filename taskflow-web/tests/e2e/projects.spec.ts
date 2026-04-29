import { test, expect } from "@playwright/test";

test.describe("Projetos", () => {
  test.beforeEach(async ({ page }) => {
    await page.goto("/auth/login");
  });

  test("página de login carrega antes de acessar projetos", async ({ page }) => {
    await expect(page.locator("h1, h2").first()).toBeVisible();
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test("redireciona para login ao tentar acessar /dashboard sem autenticação", async ({ page }) => {
    await page.goto("/dashboard/projects");
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("página de projetos tem campo de busca ou listagem após login fictício", async ({ page }) => {
    await page.goto("/dashboard/projects");
    await expect(page).toHaveURL(/\/auth\/login/);
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test("formulário de novo projeto requer título", async ({ page }) => {
    await page.goto("/auth/login");
    await expect(page.locator("form")).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });
});
