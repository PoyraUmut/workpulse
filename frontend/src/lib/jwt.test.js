import test from "node:test";
import assert from "node:assert/strict";

import { readRoleFromAccessToken } from "./jwt.js";

function createToken(payload) {
  return `header.${Buffer.from(JSON.stringify(payload)).toString("base64url")}.signature`;
}

test("readRoleFromAccessToken reads employee roles from unpadded JWT payloads", () => {
  assert.equal(readRoleFromAccessToken(createToken({ role: "EMPLOYEE" })), "EMPLOYEE");
});

test("readRoleFromAccessToken reads administrator roles from JWT payloads", () => {
  assert.equal(readRoleFromAccessToken(createToken({ role: "ADMIN" })), "ADMIN");
});

test("readRoleFromAccessToken returns null for malformed tokens", () => {
  assert.equal(readRoleFromAccessToken("invalid-token"), null);
  assert.equal(readRoleFromAccessToken("header.not-base64.signature"), null);
});
