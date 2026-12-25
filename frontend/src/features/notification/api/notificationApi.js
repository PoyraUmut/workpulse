import { api } from "../../../lib/axios";

export async function getNotifications() {
  const response = await api.get("/api/v1/notifications", {
    params: { page: 0, size: 50, sort: "createdAt,desc" },
  });
  return response.data;
}

export async function getUnreadNotificationCount() {
  const response = await api.get("/api/v1/notifications/unread-count");
  return response.data;
}

export async function markNotificationAsRead(id) {
  const response = await api.patch(`/api/v1/notifications/${id}/read`);
  return response.data;
}

export async function deleteNotification(id) {
  await api.delete(`/api/v1/notifications/${id}`);
}
