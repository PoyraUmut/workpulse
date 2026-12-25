import axios from "axios";
import { toast } from "sonner";

import { clearSession, getAccessToken, readSession, saveSession } from "../features/auth/authSession";

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  withCredentials: true,
  headers: {
    "Content-Type": "application/json",
  },
});

let refreshPromise = null;

api.interceptors.request.use((config) => {
  const accessToken = getAccessToken();

  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }

  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error.response?.status;
    const originalRequest = error.config;
    const isAuthenticationRequest = originalRequest?.url?.includes("/api/v1/auth/login")
      || originalRequest?.url?.includes("/api/v1/auth/refresh");

    if (status === 401 && originalRequest && !originalRequest._retry && !isAuthenticationRequest) {
      const session = readSession();

      if (session?.accessToken) {
        originalRequest._retry = true;

        try {
          if (!refreshPromise) {
            refreshPromise = api.post("/api/v1/auth/refresh").then(({ data }) => {
              const nextSession = {
                accessToken: data.accessToken,
                tokenType: data.tokenType,
              };
              saveSession(nextSession);
              return nextSession;
            }).finally(() => {
              refreshPromise = null;
            });
          }

          const nextSession = await refreshPromise;
          originalRequest.headers.Authorization = `Bearer ${nextSession.accessToken}`;
          return api(originalRequest);
        } catch {
          clearSession();
          if (window.location.pathname !== "/login") {
            window.location.assign("/login");
          }
          return Promise.reject(error);
        }
      }

      clearSession();

      if (window.location.pathname !== "/login") {
        window.location.assign("/login");
      }
    }

    if (status === 403) {
      toast.error("You do not have permission to perform this action.");
    }

    return Promise.reject(error);
  }
);
