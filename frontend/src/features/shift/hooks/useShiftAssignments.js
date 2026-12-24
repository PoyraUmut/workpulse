import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createShiftAssignments,
  getEmployeeShiftAssignments,
  getMyShiftAssignments,
  getShiftAssignments,
  getShiftTemplates,
} from "../api/shiftApi";

export function useShiftTemplates() {
  return useQuery({ queryKey: ["shift-templates"], queryFn: getShiftTemplates });
}

export function useShiftAssignments(enabled = true) {
  return useQuery({ queryKey: ["shift-assignments"], queryFn: getShiftAssignments, enabled });
}

export function useMyShiftAssignments(enabled = true) {
  return useQuery({ queryKey: ["shift-assignments", "mine"], queryFn: getMyShiftAssignments, enabled });
}

export function useEmployeeShiftAssignments(employeeId, enabled = true) {
  return useQuery({
    queryKey: ["shift-assignments", employeeId],
    queryFn: () => getEmployeeShiftAssignments(employeeId),
    enabled: enabled && Boolean(employeeId),
  });
}

export function useCreateShiftAssignments() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createShiftAssignments,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-assignments"] }),
  });
}