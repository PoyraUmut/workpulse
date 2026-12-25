import { api } from "../../../lib/axios";

export async function getOwnAttendance() {
  const response = await api.get("/api/v1/attendance/mine", {
    params: { page: 0, size: 50, sort: "workDate,desc" },
  });
  return response.data;
}

export async function getTeamAttendance() {
  const response = await api.get("/api/v1/attendance", {
    params: { page: 0, size: 100, sort: "workDate,desc" },
  });
  return response.data;
}

export async function checkInCurrentEmployee() {
  const response = await api.post("/api/v1/attendance/mine/check-in");
  return response.data;
}

export async function checkOutCurrentEmployee() {
  const response = await api.post("/api/v1/attendance/mine/check-out");
  return response.data;
}

export async function startCurrentEmployeeBreak() {
  const response = await api.post("/api/v1/attendance/mine/break/start");
  return response.data;
}

export async function endCurrentEmployeeBreak() {
  const response = await api.post("/api/v1/attendance/mine/break/end");
  return response.data;
}

export async function approveAttendanceOvertime(attendanceId) {
  const response = await api.post(`/api/v1/attendance/${attendanceId}/overtime/approve`);
  return response.data;
}

export async function rejectAttendanceOvertime(attendanceId) {
  const response = await api.post(`/api/v1/attendance/${attendanceId}/overtime/reject`);
  return response.data;
}

export async function recoverOpenAttendance(attendanceId, recovery) {
  const response = await api.post(
    `/api/v1/attendance/${attendanceId}/recover`,
    recovery
  );
  return response.data;
}
