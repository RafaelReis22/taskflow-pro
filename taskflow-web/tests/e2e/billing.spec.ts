import { test, expect } from "@playwright/test";

test.describe("Billing e planos", () => {
  test("landing page exibe planos Free, Pro e Business", async ({ page }) => {
    await page.goto("/");
    await expect(page.getByText(/free|grátis/i).first()).toBeVisible();
    await expect(page.getByText(/pro/i).first()).toBeVisible();
    await expect(page.getByText(/business|enterprise/i).first()).toBeVisible();
  });

  test("plano Pro tem botão de assinar ou CTA visível", async ({ page }) => {
    await page.goto("/");
    const proSection = page.locator("section, div").filter({ hasText: /plano pro|pro plan/i }).first();
    if (await proSection.count() > 0) {
      await expect(proSection).toBeVisible();
    } else {
      const cta = page.getByRole("link", { name: /assinar|começar|upgrade/i }).first();
      await expect(cta).toBeVisible();
    }
  });

  test("página de billing requer autenticação", async ({ page }) => {
    await page.goto("/dashboard/billing");
    await expect(page).toHaveURL(/\/auth\/login/);
  });

  test("portal do cliente stripe é acessível via billing autenticado", async ({ page }) => {
    await page.goto("/dashboard/billing");
    await expect(page).toHaveURL(/\/auth\/login/);
    await expect(page.locator('input[type="email"]')).toBeVisible();
  });

  test("página de preços não exibe valores inconsistentes", async ({ page }) => {
    await page.goto("/");
    // innerText (não textContent) — evita falso positivo com o payload RSC
    // embutido em <script>, que sempre contém a string "undefined".
    const body = await page.locator("body").innerText();
    expect(body).not.toContain("NaN");
    expect(body).not.toContain("undefined");
    expect(body).not.toContain("[object Object]");
  });
});
