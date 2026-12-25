import test from "node:test";
import assert from "node:assert/strict";

import { getApiError } from "./apiError.js";

test("getApiError returns the server message and field errors", () => {
  assert.deepEqual(
    getApiError({
      response: {
        data: {
          message: "Invalid request.",
          errors: { email: "Email is already in use." },
        },
      },
    }),
    {
      message: "Invalid request.",
      fieldErrors: { email: "Email is already in use." },
    }
  );
});

test("getApiError returns safe defaults when the response is missing", () => {
  assert.deepEqual(getApiError(new Error("Network error")), {
    message: "Something went wrong. Please try again.",
    fieldErrors: {},
  });
});

test("getApiError preserves an empty field error map", () => {
  assert.deepEqual(
    getApiError({ response: { data: { message: "Access denied." } } }),
    {
      message: "Access denied.",
      fieldErrors: {},
    }
  );
});