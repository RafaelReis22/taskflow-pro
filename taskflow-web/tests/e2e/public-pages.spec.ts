import { test, expect } from "@playwright/test";

test.describe("Páginas públicas", () => {
  test("health check retorna status UP", async ({ request }) => {
    const response = await request.get("/api/health");
    expect(response.status()).toBe(200);
    const body = await response.json();
    expect(body.status).toBe("UP");
  });

  test("página de registro exibe todos os campos", async ({ page }) => {
    await page.goto("/auth/register");
    await expect(page.locator("h1")).toContainText("Criar conta");
    await expect(page.locator('input[id="name"]')).toBeVisible();
    await expect(page.locator('input[id="organizationName"]')).toBeVisible();
    await expect(page.locator('input[id="email"]')).toBeVisible();
    await expect(page.locator('input[id="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test("página de registro exibe validação de senha fraca", async ({ page }) => {
    await page.goto("/auth/register");
    await page.fill('input[id="name"]', "Teste");
    await page.fill('input[id="organizationName"]', "Empresa");
    await page.fill('input[id="email"]', "teste@empresa.com");
    await page.fill('input[id="password"]', "fraca");
    await page.click('button[type="submit"]');
    await expect(page.locator("text=Mínimo 8 caracteres")).toBeVisible();
  });

  test("link 'Já tem conta?' em register leva ao login", async ({ page }) => {
    await page.goto("/auth/register");
    await page.click("text=Entrar");
    await expect(page).toHaveURL("/auth/login");
  });
});
