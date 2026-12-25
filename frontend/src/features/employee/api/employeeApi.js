import { api } from "../../../lib/axios";

export async function getEmployees() {
  const response = await api.get("/api/v1/employees", {
    params: { page: 0, size: 100, sort: "lastName,asc" },
  });

  return response.data;
}

export async function getEmployee(id) {
  const response = await api.get(`/api/v1/employees/${id}`);

  return response.data;
}

export async function getBranches() {
  const response = await api.get("/api/v1/branches", {
    params: { page: 0, size: 100, sort: "name,asc" },
  });
  return response.data;
}

export async function getDepartments() {
  const response = await api.get("/api/v1/departments", {
    params: { page: 0, size: 100, sort: "name,asc" },
  });

  return response.data;
}

export async function createEmployee(employee) {
  const response = await api.post("/api/v1/employees", employee);

  return response.data;
}

export async function updateEmployee({ id, employee }) {
  const response = await api.put(`/api/v1/employees/${id}`, employee);

  return response.data;
}

export async function offboardEmployee({ id, request }) {
  await api.patch(`/api/v1/employees/${id}/offboard`, request);
}

export async function rehireEmployee({ id, rehire }) {
  const response = await api.post(`/api/v1/employees/${id}/rehire`, rehire);
  return response.data;
}

export async function getEmploymentPeriods(id) {
  const response = await api.get(`/api/v1/employees/${id}/employment-periods`);
  return response.data;
}

export async function getAssignmentHistory(id) {
  const response = await api.get(`/api/v1/employees/${id}/assignments`);
  return response.data;
}

export async function getMyTeam() {
  const response = await api.get("/api/v1/employees/my-team", {
    params: { page: 0, size: 100, sort: "lastName,asc" },
  });
  return response.data;
}

export async function resendEmployeeInvitation(id) {
  await api.post(`/api/v1/invitations/employees/${id}/resend`);
}
