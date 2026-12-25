import { api } from "../../../lib/axios";

export async function getCurrentSubscription() {
  const response = await api.get("/api/v1/subscriptions/me");
  return response.data;
}

export async function scheduleSubscriptionCancellation() {
  const response = await api.post("/api/v1/subscriptions/cancellation");
  return response.data;
}

export async function getMySubscriptionPayments() {
  const response = await api.get("/api/v1/subscriptions/payments/mine");
  return response.data;
}

export async function submitSubscriptionPayment(payload) {
  const response = await api.post("/api/v1/subscriptions/payments", payload);
  return response.data;
}

export async function getPendingSubscriptionPayments() {
  const response = await api.get("/api/v1/subscriptions/payments/pending");
  return response.data;
}

export async function approveSubscriptionPayment(paymentId, payload) {
  const response = await api.post(`/api/v1/subscriptions/payments/${paymentId}/approve`, payload);
  return response.data;
}

export async function rejectSubscriptionPayment(paymentId, reviewNote) {
  const response = await api.post(`/api/v1/subscriptions/payments/${paymentId}/reject`, reviewNote, {
    headers: { "Content-Type": "text/plain" },
  });
  return response.data;
}

export async function downloadOrganizationExport() {
  const response = await api.get("/api/v1/exports/organization", {
    responseType: "blob",
  });
  const url = window.URL.createObjectURL(response.data);
  const link = document.createElement("a");
  link.href = url;
  link.download = `workpulse-export-${new Date().toISOString().slice(0, 10)}.zip`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(url);
}
