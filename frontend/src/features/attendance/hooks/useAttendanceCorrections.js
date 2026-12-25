import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  approveAttendanceCorrection,
  createAttendanceCorrection,
  getMyAttendanceCorrections,
  getPendingAttendanceCorrections,
  rejectAttendanceCorrection,
} from "../api/attendanceCorrectionApi";

export function useMyAttendanceCorrections(enabled = true) {
  return useQuery({
    queryKey: ["attendance-corrections", "mine"],
    queryFn: getMyAttendanceCorrections,
    enabled,
  });
}

export function usePendingAttendanceCorrections(enabled = true) {
  return useQuery({
    queryKey: ["attendance-corrections", "pending"],
    queryFn: getPendingAttendanceCorrections,
    enabled,
  });
}

function useCorrectionMutation(mutationFn) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["attendance-corrections"] });
      queryClient.invalidateQueries({ queryKey: ["attendance"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useCreateAttendanceCorrection() {
  return useCorrectionMutation(createAttendanceCorrection);
}

export function useApproveAttendanceCorrection() {
  return useCorrectionMutation(approveAttendanceCorrection);
}

export function useRejectAttendanceCorrection() {
  return useCorrectionMutation(rejectAttendanceCorrection);
}