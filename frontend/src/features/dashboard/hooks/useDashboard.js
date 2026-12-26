import { useQuery } from "@tanstack/react-query";

import { getDashboardData } from "../services/dashboardService";
import { getMonthlyWorkforcePlan } from "../api/dashboardApi";

export function useDashboard() {
  return useQuery({
    queryKey: ["dashboard"],
    queryFn: getDashboardData,
  });
}

export function useMonthlyWorkforcePlan(year, month, enabled = true) {
  return useQuery({
    queryKey: ["monthly-workforce-plan", year, month],
    queryFn: () => getMonthlyWorkforcePlan(year, month),
    enabled: enabled && Number.isInteger(year) && Number.isInteger(month) && month >= 1 && month <= 12,
  });
}
