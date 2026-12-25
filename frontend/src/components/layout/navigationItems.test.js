import test from "node:test";
import assert from "node:assert/strict";

import { ROUTES } from "../../lib/routes.js";
import { getNavigationItems } from "./navigationItems.js";

const routeList = (role) => getNavigationItems(role).map((item) => item.to);

test("employee navigation contains only self-service destinations", () => {
  const routes = routeList("EMPLOYEE");

  assert.deepEqual(routes, [
    ROUTES.DASHBOARD,
    ROUTES.ATTENDANCE,
    ROUTES.LEAVES,
    ROUTES.SHIFTS,
    ROUTES.DOCUMENTS,
    ROUTES.NOTIFICATIONS,
    ROUTES.PAYROLL,
  ]);
  assert.equal(routes.includes(ROUTES.EMPLOYEES), false);
  assert.equal(routes.includes(ROUTES.BRANCHES), false);
  assert.equal(routes.includes(ROUTES.DEPARTMENTS), false);
  assert.equal(routes.includes(ROUTES.SUBSCRIPTION), false);
});

test("manager navigation contains team operations but not organization administration", () => {
  const routes = routeList("MANAGER");

  assert.equal(routes.includes(ROUTES.MY_TEAM), true);
  assert.equal(routes.includes(ROUTES.ATTENDANCE), true);
  assert.equal(routes.includes(ROUTES.LEAVES), true);
  assert.equal(routes.includes(ROUTES.EMPLOYEES), false);
  assert.equal(routes.includes(ROUTES.BRANCHES), false);
  assert.equal(routes.includes(ROUTES.SUBSCRIPTION), false);
});

test("administrator navigation contains organization management", () => {
  const routes = routeList("ADMIN");

  assert.equal(routes.includes(ROUTES.EMPLOYEES), true);
  assert.equal(routes.includes(ROUTES.BRANCHES), true);
  assert.equal(routes.includes(ROUTES.DEPARTMENTS), true);
  assert.equal(routes.includes(ROUTES.PAYROLL), true);
  assert.equal(routes.includes(ROUTES.SUBSCRIPTION), true);
});

test("super administrator navigation is limited to platform operations", () => {
  assert.deepEqual(routeList("SUPER_ADMIN"), [
    ROUTES.PLATFORM_PAYMENTS,
    ROUTES.SUPPORT,
  ]);
});

test("unknown roles receive no navigation destinations", () => {
  assert.deepEqual(getNavigationItems(null), []);
  assert.deepEqual(getNavigationItems("UNKNOWN"), []);
});
