import { expect, test } from "@playwright/test";

test("login form validates required credentials", async ({ page }) => {
  await page.goto("/login");

  await page.getByRole("button", { name: "Sign In" }).click();

  await expect(page.getByText("Email is required.")).toBeVisible();
  await expect(page.getByText("Password is required.")).toBeVisible();
});

test("invalid email is rejected before an authentication request", async ({ page }) => {
  let authenticationRequests = 0;
  await page.route("**/api/v1/auth/login", async (route) => {
    authenticationRequests += 1;
    await route.continue();
  });

  await page.goto("/login");
  await page.getByLabel("Email").fill("not-an-email");
  await page.getByLabel("Password").fill("test-password");
  await page.getByRole("button", { name: "Sign In" }).click();

  const emailInput = page.getByLabel("Email");
  expect(await emailInput.evaluate((element) => element.validity.valid)).toBe(false);
  expect(authenticationRequests).toBe(0);
});

test("unauthenticated users are redirected from protected routes", async ({ page }) => {
  await page.goto("/dashboard");

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole("heading", { name: "WorkPulse" })).toBeVisible();
});
