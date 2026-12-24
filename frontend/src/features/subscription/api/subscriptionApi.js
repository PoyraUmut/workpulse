import { api } from "../../../lib/axios";

export async function getCurrentSubscription() {
  const response = await api.get("/api/v1/subscriptions/me");
  return response.data;
}

export async function scheduleSubscriptionCancellation() {
  const response = await api.post("/api/v1/subscriptions/cancellation");
  return response.data;
}
