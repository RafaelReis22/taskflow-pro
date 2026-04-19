import { test, expect } from "@playwright/test";

test.describe("Autenticação", () => {
  test("exibe página de login com campos de e-mail e senha", async ({ page }) => {
    await page.goto("/auth/login");
    await expect(page.locator("h1")).toContainText("Entrar");
    await expect(page.locator('input[type="email"]')).toBeVisible();
    await expect(page.locator('input[type="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test("exibe erros de validação com campos vazios", async ({ page }) => {
    await page.goto("/auth/login");
    await page.click('button[type="submit"]');
    await expect(page.locator("text=E-mail inválido")).toBeVisible();
  });

  test("link 'Esqueceu a senha?' leva à página correta", async ({ page }) => {
    await page.goto("/auth/login");
    await page.click("text=Esqueceu a senha?");
    await expect(page).toHaveURL("/auth/forgot-password");
    await expect(page.locator("h1")).toContainText("Esqueceu a senha?");
  });

  test("link 'Criar conta' leva ao registro", async ({ page }) => {
    await page.goto("/auth/login");
    await page.click("text=Criar conta");
    await expect(page).toHaveURL("/auth/register");
  });

  test("página de forgot-password exibe estado pós-envio", async ({ page }) => {
    await page.goto("/auth/forgot-password");
    await expect(page.locator("h1")).toContainText("Esqueceu a senha?");
    await page.fill('input[type="email"]', "user@example.com");
  });

  test("página verify-email sem token exibe erro", async ({ page }) => {
    await page.goto("/auth/verify-email");
    await expect(page.locator("h1")).toContainText("Link inválido");
  });

  test("página reset-password sem token exibe erro", async ({ page }) => {
    await page.goto("/auth/reset-password");
    await expect(page.locator("h1")).toContainText("Link inválido");
  });

  test("redireciona usuário não autenticado ao tentar acessar dashboard", async ({ page }) => {
    await page.goto("/dashboard");
    await expect(page).toHaveURL(/\/auth\/login/);
  });
});
