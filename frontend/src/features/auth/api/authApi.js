import { api } from "../../../lib/axios";

const AUTH_BASE_URL = "/api/v1/auth";
const ONBOARDING_URL = "/api/v1/onboarding";
const INVITATION_URL = "/api/v1/invitations";

export async function login(credentials) {
  const response = await api.post(`${AUTH_BASE_URL}/login`, credentials);
  return response.data;
}

export async function verifyMfaLogin(request) {
  const response = await api.post(`${AUTH_BASE_URL}/mfa/verify-login`, request);
  return response.data;
}

export async function logout() {
  await api.post(`${AUTH_BASE_URL}/logout`);
}

export async function activateInvitation(request) {
  await api.post(`${INVITATION_URL}/activate`, request);
}

export async function onboard(request) {
  const response = await api.post(ONBOARDING_URL, request);
  return response.data;
}
