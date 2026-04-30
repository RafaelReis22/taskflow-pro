import { test, expect } from "@playwright/test";

test.describe("Tarefas", () => {
  test("redireciona para login ao acessar kanban sem autenticação", async ({ page }) => {
    await page.goto("/dashboard/projects/any-id");
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("página de login tem campos de email e senha", async ({ page }) => {
    await page.goto("/auth/login");
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
  });

  test("login com credenciais inválidas mantém na página de login", async ({ page }) => {
    await page.goto("/auth/login");
    await page.fill('input[type="email"]', "invalido@example.com");
    await page.fill('input[type="password"]', "SenhaErrada@99");
    await page.click('button[type="submit"]');
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("link para criar conta está disponível na página de login", async ({ page }) => {
    await page.goto("/auth/login");
    const registrarLink = page.getByRole("link", { name: /criar conta|registrar|sign up/i });
    await expect(registrarLink).toBeVisible();
  });
});
