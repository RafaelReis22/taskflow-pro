import { test, expect } from "@playwright/test";

test.describe("Notificações", () => {
  test("redireciona para login ao acessar /dashboard/notifications sem autenticação", async ({ page }) => {
    await page.goto("/dashboard/notifications");
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("página de notificações requer autenticação", async ({ page }) => {
    const response = await page.goto("/dashboard/notifications");
    await expect(page).toHaveURL(/\/auth\/login/);
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test("página de forgot-password carrega sem autenticação", async ({ page }) => {
    await page.goto("/auth/forgot-password");
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test("forgot-password aceita email válido", async ({ page }) => {
    await page.goto("/auth/forgot-password");
    await page.fill('input[type="email"]', "usuario@example.com");
    await expect(page.locator('button[type="submit"]')).toBeEnabled();
  });
});
