import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createEmployee,
  getDepartments,
  getEmployees,
} from "../api/employeeApi";

export function useEmployees(enabled = true) {
  return useQuery({
    queryKey: ["employees"],
    queryFn: getEmployees,
    enabled,
  });
}

export function useDepartments(enabled = true) {
  return useQuery({
    queryKey: ["departments"],
    queryFn: getDepartments,
    enabled,
  });
}

export function useCreateEmployee() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: createEmployee,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });
}
