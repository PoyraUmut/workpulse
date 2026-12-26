import { api } from "../../../lib/axios";

export async function getDashboard() {
  const response = await api.get("/api/v1/dashboard");

  return response.data;
}

export async function getMonthlyWorkforcePlan(year, month) {
  const response = await api.get("/api/v1/reports/attendance/monthly-plan", {
    params: { year, month },
  });

  return response.data;
}
