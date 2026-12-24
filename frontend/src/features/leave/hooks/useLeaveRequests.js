import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  approveLeaveRequest,
  createOwnLeaveRequest,
  getOrganizationLeaveRequests,
  getOwnLeaveRequests,
  rejectLeaveRequest,
} from "../api/leaveApi";

export function useLeaveRequests(isEmployee) {
  return useQuery({
    queryKey: ["leave-requests", isEmployee ? "own" : "organization"],
    queryFn: isEmployee ? getOwnLeaveRequests : getOrganizationLeaveRequests,
  });
}

export function useCreateOwnLeaveRequest() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: createOwnLeaveRequest,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["leave-requests"] });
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
