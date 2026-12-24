import { api } from "../../../lib/axios";

export async function createAttendanceCorrection(payload) {
  const response = await api.post("/api/v1/attendance-corrections", payload);
  return response.data;
}

export async function getMyAttendanceCorrections() {
  const response = await api.get("/api/v1/attendance-corrections/mine", {
    params: { page: 0, size: 50, sort: "createdAt,desc" },
  });
  return response.data;
}

export async function getPendingAttendanceCorrections() {
  const response = await api.get("/api/v1/attendance-corrections/pending", {
    params: { page: 0, size: 100, sort: "createdAt,asc" },
  });
  return response.data;
}

export async function approveAttendanceCorrection(requestId) {
  const response = await api.post(`/api/v1/attendance-corrections/${requestId}/approve`);
  return response.data;
}

export async function rejectAttendanceCorrection(requestId) {
  const response = await api.post(`/api/v1/attendance-corrections/${requestId}/reject`);
  return response.data;
}