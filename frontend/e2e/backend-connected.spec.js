import { createHmac } from "node:crypto";
import { expect, test } from "@playwright/test";

function decodeBase32(secret) {
  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
  const normalized = secret.replace(/=+$/, "").toUpperCase();
  let bits = "";

  for (const character of normalized) {
    const value = alphabet.indexOf(character);
    if (value < 0) {
      throw new Error("The authenticator secret is not valid Base32.");
    }
    bits += value.toString(2).padStart(5, "0");
  }

  const bytes = [];
  for (let index = 0; index + 8 <= bits.length; index += 8) {
    bytes.push(Number.parseInt(bits.slice(index, index + 8), 2));
  }

  return Buffer.from(bytes);
}

function authenticatorCode(secret) {
  const key = decodeBase32(secret);
  const counter = BigInt(Math.floor(Date.now() / 30000));
  const message = Buffer.alloc(8);
  message.writeBigUInt64BE(counter);
  const digest = createHmac("sha1", key).update(message).digest();
  const offset = digest[digest.length - 1] & 0x0f;
  const binary = (
    ((digest[offset] & 0x7f) << 24)
    | ((digest[offset + 1] & 0xff) << 16)
    | ((digest[offset + 2] & 0xff) << 8)
    | (digest[offset + 3] & 0xff)
  );

  return String(binary % 1000000).padStart(6, "0");
}

test("owner registers a workspace, enables MFA, signs in and loads the live dashboard", async ({ page }) => {
  const unique = crypto.randomUUID();
  const email = `browser-e2e-${unique}@example.test`;
  const password = "WorkPulse-E2E-Password-2026!";

  await page.goto("/register");
  await page.getByLabel("Company Name").fill(`Browser E2E ${unique}`);
  await page.getByLabel("Full Name").fill("Browser E2E Owner");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByLabel("Confirm Password").fill(password);
  await page.getByRole("button", { name: "Create Account" }).click();

  await expect(page).toHaveURL(/\/login$/);
  await expect(page.getByRole("status")).toContainText("Workspace created");

  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign In" }).click();

  await expect(page).toHaveURL(/\/mfa-setup$/);
  await expect(page.getByRole("heading", { name: "Secure your WorkPulse account" })).toBeVisible();
  await expect(page.locator(".font-mono")).toBeVisible();
  const secret = (await page.locator(".font-mono").textContent()).trim();

  await page.getByLabel("Six-digit authenticator code").fill(authenticatorCode(secret));
  await page.getByRole("button", { name: "Enable MFA" }).click();
  await expect(page).toHaveURL(/\/login$/);

  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password", { exact: true }).fill(password);
  await page.getByRole("button", { name: "Sign In" }).click();

  await expect(page.getByLabel("Authentication code")).toBeVisible();
  await page.getByLabel("Authentication code").fill(authenticatorCode(secret));
  const dashboardResponse = page.waitForResponse((response) =>
    response.url().endsWith("/api/v1/dashboard")
    && response.request().method() === "GET"
  );
  await page.getByRole("button", { name: "Verify and Sign In" }).click();

  const response = await dashboardResponse;
  expect(response.status()).toBe(200);
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Dashboard" })).toBeVisible();
  await expect(page.getByRole("heading", { name: "Recent Activity" })).toBeVisible();
});
