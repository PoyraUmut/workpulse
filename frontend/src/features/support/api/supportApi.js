import { api } from "../../../lib/axios";

export async function getSupportTickets(isPlatform) {
  const response = await api.get(isPlatform ? "/api/v1/support/tickets/platform" : "/api/v1/support/tickets", {
    params: { page: 0, size: 50, sort: "updatedAt,desc" },
  });
  return response.data;
}

export async function getSupportTicket(ticketId, isPlatform) {
  const path = isPlatform
    ? `/api/v1/support/tickets/platform/${ticketId}`
    : `/api/v1/support/tickets/${ticketId}`;
  const response = await api.get(path);
  return response.data;
}

export async function getSupportTicketMessages(ticketId, isPlatform) {
  const path = isPlatform
    ? `/api/v1/support/tickets/platform/${ticketId}/messages`
    : `/api/v1/support/tickets/${ticketId}/messages`;
  const response = await api.get(path);
  return response.data;
}

export async function createSupportTicket(payload) {
  const response = await api.post("/api/v1/support/tickets", payload);
  return response.data;
}

export async function replyToSupportTicket({ ticketId, message, isPlatform }) {
  const path = isPlatform
    ? `/api/v1/support/tickets/platform/${ticketId}/messages`
    : `/api/v1/support/tickets/${ticketId}/messages`;
  const response = await api.post(path, { message });
  return response.data;
}

export async function updateSupportTicketStatus({ ticketId, status }) {
  const response = await api.patch(`/api/v1/support/tickets/platform/${ticketId}/status`, { status });
  return response.data;
}
