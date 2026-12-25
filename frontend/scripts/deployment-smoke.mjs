import test from "node:test";
import assert from "node:assert/strict";
import { spawn } from "node:child_process";

const host = "127.0.0.1";
const port = 4179;
const origin = `http://${host}:${port}`;
const server = spawn(
  process.execPath,
  ["node_modules/vite/bin/vite.js", "preview", "--host", host, "--port", String(port), "--strictPort"],
  { stdio: "ignore" }
);

let serverReady = false;

async function waitForServer() {
  const deadline = Date.now() + 15000;

  while (Date.now() < deadline) {
    if (server.exitCode !== null) {
      throw new Error(`Vite preview exited with code ${server.exitCode}`);
    }

    try {
      const response = await fetch(origin);
      if (response.ok) {
        serverReady = true;
        return;
      }
    } catch {
      await new Promise((resolve) => setTimeout(resolve, 250));
    }
  }

  throw new Error("Vite preview did not become ready within 15 seconds.");
}

test("production preview serves the application and client-side routes", async (t) => {
  t.after(() => {
    server.kill("SIGTERM");
  });

  await waitForServer();

  const rootResponse = await fetch(origin);
  assert.equal(rootResponse.status, 200);
  const html = await rootResponse.text();
  assert.match(html, /<div id="root"><\/div>/);

  const clientRoutes = [
    "/login",
    "/dashboard",
    "/employees",
    "/my-team",
    "/attendance",
    "/leaves",
    "/shifts",
    "/payroll",
    "/documents",
    "/notifications",
    "/subscription",
    "/platform/payments",
    "/support",
  ];

  for (const route of clientRoutes) {
    const response = await fetch(`${origin}${route}`);
    assert.equal(response.status, 200, `Direct navigation should serve the app for ${route}`);
    const routeHtml = await response.text();
    assert.match(routeHtml, /<div id="root"><\\/div>/);
  }

  const scriptPath = html.match(/<script[^>]+src="([^"]+)"/)?.[1];
  assert.ok(scriptPath, "Built application script should be referenced.");

  const scriptResponse = await fetch(new URL(scriptPath, origin));
  assert.equal(scriptResponse.status, 200);
  assert.match(scriptResponse.headers.get("content-type") ?? "", /javascript/);
  assert.ok((await scriptResponse.text()).length > 0);
});