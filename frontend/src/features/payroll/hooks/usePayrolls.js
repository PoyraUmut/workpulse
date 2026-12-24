import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  approvePayroll,
  createPayroll,
  getPayrolls,
  payPayroll,
} from "../api/payrollApi";

export function usePayrolls(enabled = true) {
  return useQuery({
    queryKey: ["payrolls"],
    queryFn: getPayrolls,
    enabled,
  });
}

export function useCreatePayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createPayroll,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["payrolls"] }),
  });
}

export function useApprovePayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: approvePayroll,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["payrolls"] }),
  });
}

export function usePayPayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: payPayroll,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["payrolls"] }),
  });
}
