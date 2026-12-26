import { api } from "../../../lib/axios";

export async function getShiftTemplates() {
  const response = await api.get("/api/v1/shifts", {
    params: { page: 0, size: 100, sort: "name,asc" },
  });
  return response.data;
}

export async function getShiftAssignments() {
  const response = await api.get("/api/v1/shift-assignments", {
    params: { page: 0, size: 200, sort: "startAt,asc" },
  });
  return response.data;
}

export async function getShiftCalendar(startDate, endDate) {
  const response = await api.get("/api/v1/shift-assignments/calendar", {
    params: { startDate, endDate },
  });
  return response.data;
}

export async function getMyShiftCalendar(startDate, endDate) {
  const response = await api.get("/api/v1/shift-assignments/calendar/mine", {
    params: { startDate, endDate },
  });
  return response.data;
}

export async function getEmployeeShiftCalendar(employeeId, startDate, endDate) {
  const response = await api.get(`/api/v1/shift-assignments/calendar/employee/${employeeId}`, {
    params: { startDate, endDate },
  });
  return response.data;
}

export async function getMyShiftAssignments() {
  const response = await api.get("/api/v1/shift-assignments/mine", {
    params: { page: 0, size: 100, sort: "startAt,asc" },
  });
  return response.data;
}

export async function getEmployeeShiftAssignments(employeeId) {
  const response = await api.get(`/api/v1/shift-assignments/employee/${employeeId}`, {
    params: { page: 0, size: 100, sort: "startAt,asc" },
  });
  return response.data;
}

export async function createShiftAssignments(assignment) {
  const response = await api.post("/api/v1/shift-assignments", assignment);
  return response.data;
}
export async function updateShiftAssignment(assignmentId, assignment) {
  const response = await api.put("/api/v1/shift-assignments/" + assignmentId, assignment);
  return response.data;
}

export async function cancelShiftAssignment(assignmentId) {
  await api.delete("/api/v1/shift-assignments/" + assignmentId);
}

export async function createShiftTemplate(template) {
  const response = await api.post("/api/v1/shifts", template);
  return response.data;
}

export async function updateShiftTemplate(shiftId, template) {
  const response = await api.put("/api/v1/shifts/" + shiftId, template);
  return response.data;
}

export async function deactivateShiftTemplate(shiftId) {
  await api.delete("/api/v1/shifts/" + shiftId);
}

export async function getShiftAssignmentHistory() {
  const response = await api.get("/api/v1/shift-assignments/history", {
    params: { page: 0, size: 200, sort: "startAt,desc" },
  });
  return response.data;
}

export async function getShiftReportSummary() {
  const response = await api.get("/api/v1/reports/shifts");
  return response.data;
}

export async function createBulkShiftAssignments(assignments) {
  const response = await api.post("/api/v1/shift-assignments/bulk", assignments);
  return response.data;
}
