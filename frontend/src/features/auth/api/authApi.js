import { api } from "../../../lib/axios";

const AUTH_BASE_URL = "/api/v1/auth";
const ONBOARDING_URL = "/api/v1/onboarding";

export async function login(credentials) {
  const response = await api.post(`${AUTH_BASE_URL}/login`, credentials);

  return response.data;
}

export async function onboard(request) {
  const response = await api.post(ONBOARDING_URL, request);

  return response.data;
}
