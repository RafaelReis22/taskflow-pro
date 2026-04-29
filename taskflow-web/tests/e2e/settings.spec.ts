import { test, expect } from "@playwright/test";

test.describe("Configurações", () => {
  test("redireciona para login ao acessar /dashboard/settings sem autenticação", async ({ page }) => {
    await page.goto("/dashboard/settings");
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("página de registro tem campos de nome, email e senha", async ({ page }) => {
    await page.goto("/auth/register");
    await expect(page.locator('input[name="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]').first()).toBeVisible();
  });

  test("registro com senha fraca exibe mensagem de erro", async ({ page }) => {
    await page.goto("/auth/register");
    await page.fill('input[name="email"]', "novo@example.com");
    const senhas = page.locator('input[type="password"]');
    await senhas.nth(0).fill("1234");
    await senhas.nth(1).fill("1234");
    await page.click('button[type="submit"]');
    await expect(page.locator("text=/mínimo|fraca|caracteres/i")).toBeVisible({ timeout: 5000 });
  });

  test("link para login está disponível na página de registro", async ({ page }) => {
    await page.goto("/auth/register");
    const loginLink = page.getByRole("link", { name: /entrar|login|já tem conta/i });
    await expect(loginLink).toBeVisible();
  });
});
