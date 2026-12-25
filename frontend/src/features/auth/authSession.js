const SESSION_STORAGE_KEY = "workpulse.auth.session";

export function readSession() {
  const serializedSession = window.sessionStorage.getItem(SESSION_STORAGE_KEY);

  if (!serializedSession) {
    return null;
  }

  try {
    const session = JSON.parse(serializedSession);

    if (!session?.accessToken) {
      window.sessionStorage.removeItem(SESSION_STORAGE_KEY);
      return null;
    }

    return session;
  } catch {
    window.sessionStorage.removeItem(SESSION_STORAGE_KEY);

    return null;
  }
}

export function saveSession(session) {
  window.sessionStorage.setItem(SESSION_STORAGE_KEY, JSON.stringify(session));
}

export function clearSession() {
  window.sessionStorage.removeItem(SESSION_STORAGE_KEY);
}

export function getAccessToken() {
  return readSession()?.accessToken ?? null;
}
