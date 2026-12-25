import { activateInvitation, login, onboard, verifyMfaLogin } from "../api/authApi";

export async function loginUser(credentials) {
  return await login(credentials);
}

export async function verifyMfaLoginUser(request) {
  return await verifyMfaLogin(request);
}

export async function activateEmployeeInvitation(request) {
  return await activateInvitation(request);
}

export async function onboardWorkspace(request) {
  return await onboard(request);
}
