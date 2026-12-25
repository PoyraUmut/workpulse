import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  approveLeaveRequest,
  cancelOwnLeaveRequest,
  createOwnLeaveRequest,
  getOrganizationLeaveRequests,
  getOwnLeaveRequests,
  getOwnLeaveBalance,
  rejectLeaveRequest,
} from "../api/leaveApi";

export function useOwnLeaveBalance(enabled = true) {
  return useQuery({
    queryKey: ["leave-balance", "own"],
    queryFn: getOwnLeaveBalance,
    enabled,
  });
}

export function useLeaveRequests(isEmployee, enabled = true) {
  return useQuery({
    queryKey: ["leave-requests", isEmployee ? "own" : "organization"],
    queryFn: isEmployee ? getOwnLeaveRequests : getOrganizationLeaveRequests,
    enabled,
  });
}

export function useCreateOwnLeaveRequest() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: createOwnLeaveRequest,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["leave-requests"] });
      queryClient.invalidateQueries({ queryKey: ["leave-balance"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

function useLeaveDecision(mutationFn) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["leave-requests"] });
      queryClient.invalidateQueries({ queryKey: ["leave-balance"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useApproveLeaveRequest() {
  return useLeaveDecision(approveLeaveRequest);
}

export function useRejectLeaveRequest() {
  return useLeaveDecision(rejectLeaveRequest);
}

export function useCancelOwnLeaveRequest() {
  return useLeaveDecision(cancelOwnLeaveRequest);
}
