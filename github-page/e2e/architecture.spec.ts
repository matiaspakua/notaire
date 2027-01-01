import { expect, test } from "@playwright/test";
import AxeBuilder from "@axe-core/playwright";

const OLD_VIEW_IDS = [
  "index",
  "context",
  "containers",
  "backend",
  "frontend",
  "modManagement",
  "modPeople",
  "modDocuments",
  "modProtocol",
  "modMoney",
  "modReports",
  "modAuth",
  "security",
  "testing",
  "factory",
  "loginJwt",
  "createManagement",
  "archiveOnHold",
  "pdfReport",
  "intentLoop",
  "dev",
  "prod",
  "staging",
  "cloud",
  "observability",
  "delivery",
  "securityPipeline",
  "findings",
  "apiRequest",
  "loginMfa",
];

test("old addresses open the same view", async ({ page }) => {
  for (const id of OLD_VIEW_IDS) {
    await page.goto(`architecture-model/#/view/${id}/`);
    await expect(page).toHaveURL(new RegExp(`/notaire/architecture/#/view/${id}/`));
  }
  await page.goto("architecture-model/#/view/does-not-exist/");
  await expect(page).toHaveURL(/\/notaire\/architecture\/#\/view\/index\//);
});

test("every view is shown and opens", async ({ page }) => {
  for (const locale of ["en", "es"] as const) {
    await page.addInitScript((lang) => localStorage.setItem("notaire.lang", lang), locale);
    await page.goto("docs/architecture/model/");
    await page.waitForLoadState("networkidle");
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    );
    expect(overflow, "page scrolls sideways").toBeLessThanOrEqual(1);
    const axe = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa"]).analyze();
    expect(axe.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(" ")).slice(0, 3).join(", ")}`)).toEqual(
      [],
    );
    for (const id of OLD_VIEW_IDS) {
      const link = page.locator(`a[href*="/architecture/#/view/${id}/"]`).first();
      await expect(link, id).toBeVisible();
    }
  }
});

test("an altered old address stays on Notaire", async ({ page }) => {
  await page.goto("architecture-model/#/view/https://evil.example/");
  await expect(page).toHaveURL(/\/notaire\/architecture\//);
  expect(page.url()).not.toContain("evil.example");
  await page.goto("architecture-model/#/view/containers/?next=https://evil.example");
  await expect(page).toHaveURL(/\/notaire\/architecture\//);
  expect(page.url()).not.toContain("evil.example");
});
