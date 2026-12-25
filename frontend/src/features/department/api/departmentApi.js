import { api } from "../../../lib/axios";

export async function getDepartments() {
  const response = await api.get("/api/v1/departments", {
    params: { page: 0, size: 100, sort: "name,asc" },
  });

  return response.data;
}

export async function createDepartment(department) {
  const response = await api.post("/api/v1/departments", department);

  return response.data;
}

export async function updateDepartment({ id, department }) {
  const response = await api.put(`/api/v1/departments/${id}`, department);

  return response.data;
}

export async function deactivateDepartment(id) {
  await api.delete(`/api/v1/departments/${id}`);
}
