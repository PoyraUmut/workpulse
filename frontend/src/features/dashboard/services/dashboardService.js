import { getDashboard } from "../api/dashboardApi";

export async function getDashboardData() {
  return await getDashboard();
}
