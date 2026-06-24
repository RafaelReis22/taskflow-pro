import { test, expect } from "@playwright/test";

test.describe("Páginas públicas", () => {
  test("landing page carrega com seção hero e CTA", async ({ page }) => {
    await page.goto("/");
    await expect(page.locator("h1").first()).toBeVisible();
    const cta = page
      .getByRole("link", { name: /começar|começar grátis|criar conta|free/i })
      .first();
    await expect(cta).toBeVisible();
  });

  test("landing page exibe seção de preços", async ({ page }) => {
    await page.goto("/");
    const pricing = page.getByText(/preço|plano|pro|business/i).first();
    await expect(pricing).toBeVisible();
  });

  test("página de registro exibe todos os campos obrigatórios", async ({ page }) => {
    await page.goto("/auth/register");
    await expect(page.locator("h1, h2").first()).toContainText(
      /criar conta|registrar/i
    );
    await expect(page.locator('input[id="firstName"]')).toBeVisible();
    await expect(page.locator('input[id="lastName"]')).toBeVisible();
    await expect(page.locator('input[id="email"]')).toBeVisible();
    await expect(page.locator('input[id="password"]')).toBeVisible();
    await expect(page.locator('button[type="submit"]')).toBeVisible();
  });

  test("validação de senha fraca no registro", async ({ page }) => {
    await page.goto("/auth/register");
    await page.fill('input[id="firstName"]', "Teste");
    await page.fill('input[id="lastName"]', "Silva");
    await page.fill('input[id="email"]', "teste@empresa.com");
    await page.fill('input[id="password"]', "fraca");
    await page.click('button[type="submit"]');
    await expect(page.getByText("Mínimo 8 caracteres", { exact: true })).toBeVisible();
  });

  test("link 'Já tem conta?' em register vai para login", async ({ page }) => {
    await page.goto("/auth/register");
    await page.click("text=Entrar");
    await expect(page).toHaveURL("/auth/login");
  });

  test("página de status carrega e mostra serviços", async ({ page }) => {
    await page.goto("/status");
    await expect(page.locator("h1, h2").first()).toContainText(/status|serviço|sistema|operacional/i);
    await expect(page.getByText(/api|banco|pagamento/i).first()).toBeVisible();
  });

  test("página de changelog carrega com releases", async ({ page }) => {
    await page.goto("/changelog");
    await expect(page.locator("h1, h2").first()).toContainText(/changelog|novidade|atualização/i);
    await expect(page.getByText(/v1\.|lançamento|junho/i).first()).toBeVisible();
  });

  test("página de termos de uso carrega", async ({ page }) => {
    await page.goto("/terms");
    await expect(page.locator("h1, h2").first()).toContainText(/termos/i);
    await expect(page.locator("main, article, section").first()).toBeVisible();
  });

  test("página de privacidade carrega", async ({ page }) => {
    await page.goto("/privacy");
    await expect(page.locator("h1, h2").first()).toContainText(/privacidade/i);
    await expect(page.locator("main, article, section").first()).toBeVisible();
  });

  test("página de reembolso carrega", async ({ page }) => {
    await page.goto("/refund");
    await expect(page.locator("h1, h2").first()).toContainText(/reembolso|cancelamento/i);
    await expect(page.locator("main, article, section").first()).toBeVisible();
  });

  test("página de suporte carrega com informações de contato", async ({ page }) => {
    await page.goto("/support");
    await expect(page.locator("h1, h2").first()).toContainText(/suporte|ajuda/i);
    await expect(page.locator("main, article, section").first()).toBeVisible();
  });

  test("página 404 exibe mensagem de não encontrado", async ({ page }) => {
    await page.goto("/rota-inexistente-xyz-123");
    const body = await page.locator("body").textContent();
    expect(
      body?.toLowerCase().includes("não encontrado") ||
        body?.toLowerCase().includes("not found") ||
        body?.includes("404")
    ).toBeTruthy();
  });
});
