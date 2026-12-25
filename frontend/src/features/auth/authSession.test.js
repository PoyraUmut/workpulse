import test, { beforeEach } from "node:test";
import assert from "node:assert/strict";

import { clearSession, getAccessToken, readSession, saveSession } from "./authSession.js";

const values = new Map();

globalThis.window = {
  sessionStorage: {
    getItem(key) {
      return values.get(key) ?? null;
    },
    setItem(key, value) {
      values.set(key, value);
    },
    removeItem(key) {
      values.delete(key);
    },
  },
};

beforeEach(() => {
  values.clear();
});

test("readSession returns null when no session exists", () => {
  assert.equal(readSession(), null);
  assert.equal(getAccessToken(), null);
});

test("saveSession persists the access token and token type", () => {
  saveSession({ accessToken: "access-token", tokenType: "Bearer" });

  assert.deepEqual(readSession(), {
    accessToken: "access-token",
    tokenType: "Bearer",
  });
  assert.equal(getAccessToken(), "access-token");
});

test("readSession clears malformed session data", () => {
  values.set("workpulse.auth.session", "{invalid-json");

  assert.equal(readSession(), null);
  assert.equal(values.has("workpulse.auth.session"), false);
});

test("readSession rejects session data without an access token", () => {
  values.set("workpulse.auth.session", JSON.stringify({ tokenType: "Bearer" }));

  assert.equal(readSession(), null);
  assert.equal(values.has("workpulse.auth.session"), false);
});

test("clearSession removes the stored session", () => {
  saveSession({ accessToken: "access-token", tokenType: "Bearer" });

  clearSession();

  assert.equal(readSession(), null);
});