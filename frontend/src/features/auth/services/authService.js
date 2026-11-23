import { login, onboard } from "../api/authApi";

export async function loginUser(credentials) {
  return await login(credentials);
}

export async function onboardWorkspace(request) {
  return await onboard(request);
}
