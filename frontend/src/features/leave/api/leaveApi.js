import { api } from "../../../lib/axios";

export async function getOwnLeaveRequests() {
  const response = await api.get("/api/v1/leaves/me", {
    params: { page: 0, size: 50, sort: "startDate,desc" },
  });

  return response.data;
}

export async function getOrganizationLeaveRequests() {
  const response = await api.get("/api/v1/leaves", {
    params: { page: 0, size: 50, sort: "startDate,desc" },
  });

  return response.data;
}

export async function createOwnLeaveRequest(request) {
  const response = await api.post("/api/v1/leaves/me", request);

  return response.data;
}

export async function approveLeaveRequest(id) {
  const response = await api.put(`/api/v1/leaves/${id}/approve`);

  return response.data;
}

export async function rejectLeaveRequest(id) {
  const response = await api.put(`/api/v1/leaves/${id}/reject`);

  return response.data;
}

export async function cancelOwnLeaveRequest(id) {
  const response = await api.put(`/api/v1/leaves/${id}/cancel`);
  return response.data;
}

export async function getOwnLeaveBalance() {
  const response = await api.get("/api/v1/leaves/me/balance");
  return response.data;
}
