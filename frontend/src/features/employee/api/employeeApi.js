import { api } from "../../../lib/axios";

export async function getEmployees() {
  const response = await api.get("/api/v1/employees", {
    params: { page: 0, size: 100, sort: "lastName,asc" },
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
