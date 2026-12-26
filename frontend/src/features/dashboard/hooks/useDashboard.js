import { useQuery } from "@tanstack/react-query";

import { getDashboardData } from "../services/dashboardService";
import { getMonthlyWorkforcePlan } from "../api/dashboardApi";

export function useDashboard() {
  return useQuery({
    queryKey: ["dashboard"],
    queryFn: getDashboardData,
  });
}
