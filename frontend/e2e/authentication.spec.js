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

test("successful login stores the session and opens the dashboard", async ({ page }) => {
  await page.route("**/api/v1/auth/login", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        accessToken: "header.eyJyb2xlIjoiQURNSU4ifQ.signature",
        tokenType: "Bearer",
        mfaRequired: false,
        mfaSetupRequired: false,
      }),
    });
  });

  await page.route("**/api/v1/dashboard", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        activeEmployees: 3,
        todayPresentEmployees: 2,
        pendingLeaveRequests: 1,
        todayAbsentEmployees: 1,
        recentActivities: [],
      }),
    });
  });

  await page.route("**/api/v1/reports/attendance/monthly-plan**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        month: "2026-12",
        expectedEmployeeDays: 0,
        presentEmployeeDays: 0,
        absentEmployeeDays: 0,
        leaveEmployeeDays: 0,
        attendanceRate: 0,
        plannedHours: 0,
        actualHours: 0,
        days: [],
      }),
    });
  });

  await page.route("**/api/v1/branches**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ content: [] }),
    });
  });

  await page.route("**/api/v1/departments**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ content: [] }),
    });
  });

  await page.route("**/api/v1/employees**", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ content: [] }),
    });
  });

  await page.route("**/api/v1/notifications/unread-count", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: "0",
    });
  });

  await page.goto("/login");
  await page.getByLabel("Email").fill("admin@example.com");
  await page.getByLabel("Password").fill("Valid-password-123!");
  await page.getByRole("button", { name: "Sign In" }).click();

  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Dashboard" })).toBeVisible();
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem("workpulse.auth.session")))
    .toContain("header.eyJyb2xlIjoiQURNSU4ifQ.signature");
});

test("employee can submit a leave request and see it in the request list", async ({ page }) => {
  const token = "header.eyJyb2xlIjoiRU1QTE9ZRUUifQ.signature";
  await page.addInitScript((accessToken) => {
    sessionStorage.setItem("workpulse.auth.session", JSON.stringify({
      accessToken,
      tokenType: "Bearer",
    }));
  }, token);

  let createdRequest = null;

  await page.route("**/api/v1/leaves/me**", async (route) => {
    if (route.request().method() === "POST") {
      const payload = route.request().postDataJSON();
      createdRequest = {
        ...payload,
        id: "leave-request-1",
        employeeName: "Test Employee",
        totalDays: 1,
        status: "PENDING",
      };
      await route.fulfill({
        status: 201,
        contentType: "application/json",
        body: JSON.stringify(createdRequest),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({ content: createdRequest ? [createdRequest] : [] }),
    });
  });

  await page.route("**/api/v1/leaves/me/balance", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        leaveYear: new Date().getFullYear(),
        remainingDays: 10,
        entitlementDays: 14,
        carryOverDays: 0,
        usedDays: 4,
      }),
    });
  });

  await page.route("**/api/v1/notifications/unread-count", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: "0",
    });
  });

  const start = new Date();
  start.setDate(start.getDate() + 7);
  const end = new Date(start);
  const toDateInput = (date) => {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
  };

  await page.goto("/leaves");
  await expect(page.getByRole("heading", { name: "İzin Yönetimi" })).toBeVisible();
  await page.locator('input[type="date"]').nth(0).fill(toDateInput(start));
  await page.locator('input[type="date"]').nth(1).fill(toDateInput(end));
  await page.getByPlaceholder("Onaylayacak kişiye kısa bir not ekleyin").fill("Playwright leave request");
  await page.getByRole("button", { name: "Talep gönder" }).click();

  await expect(page.getByText("Playwright leave request")).toBeVisible();
  expect(createdRequest).toMatchObject({
    leaveType: "ANNUAL",
    startDate: toDateInput(start),
    endDate: toDateInput(end),
    reason: "Playwright leave request",
  });
});

test("manager can approve a pending employee leave request", async ({ page }) => {
  const token = "header.eyJyb2xlIjoiQURNSU4ifQ.signature";
  await page.addInitScript((accessToken) => {
    sessionStorage.setItem("workpulse.auth.session", JSON.stringify({
      accessToken,
      tokenType: "Bearer",
    }));
  }, token);

  const start = new Date();
  start.setDate(start.getDate() + 10);
  const end = new Date(start);
  const toDateInput = (date) => {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
  };
  let status = "PENDING";

  await page.route("**/api/v1/leaves**", async (route) => {
    const request = route.request();
    if (request.method() === "PUT" && request.url().includes("/approve")) {
      status = "APPROVED";
      await route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          id: "leave-request-2",
          employeeName: "Employee Under Review",
          leaveType: "ANNUAL",
          startDate: toDateInput(start),
          endDate: toDateInput(end),
          totalDays: 1,
          status,
        }),
      });
      return;
    }

    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        content: [{
          id: "leave-request-2",
          employeeName: "Employee Under Review",
          leaveType: "ANNUAL",
          startDate: toDateInput(start),
          endDate: toDateInput(end),
          totalDays: 1,
          status,
        }],
      }),
    });
  });

  await page.route("**/api/v1/notifications/unread-count", async (route) => {
    await route.fulfill({
      status: 200,
      contentType: "application/json",
      body: "0",
    });
  });

  await page.goto("/leaves");
  await expect(page.getByText("Bekliyor")).toBeVisible();
  await page.getByRole("button", { name: "Onayla" }).click();
  await expect(page.getByText("Onaylandı")).toBeVisible();
  expect(status).toBe("APPROVED");
});
