export function readRoleFromAccessToken(accessToken) {
  try {
    const payload = accessToken.split(".")[1];
    if (!payload) {
      return null;
    }

    const normalizedPayload = payload
      .replace(/-/g, "+")
      .replace(/_/g, "/")
      .padEnd(Math.ceil(payload.length / 4) * 4, "=");

    return JSON.parse(atob(normalizedPayload)).role ?? null;
  } catch {
    return null;
  }
}
