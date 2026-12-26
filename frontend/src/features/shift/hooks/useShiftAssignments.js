import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createShiftAssignments,
  createBulkShiftAssignments,
  getEmployeeShiftAssignments,
  getMyShiftAssignments,
  getShiftAssignments,
  getShiftCalendar,
  getMyShiftCalendar,
  getEmployeeShiftCalendar,
  getShiftAssignmentHistory,
  getShiftReportSummary,
  getShiftTemplates,
  updateShiftAssignment,
  cancelShiftAssignment,
  createShiftTemplate,
  updateShiftTemplate,
  deactivateShiftTemplate,
} from "../api/shiftApi";

export function useShiftTemplates() {
  return useQuery({ queryKey: ["shift-templates"], queryFn: getShiftTemplates });
}

export function useShiftAssignments(enabled = true) {
  return useQuery({ queryKey: ["shift-assignments"], queryFn: getShiftAssignments, enabled });
}

export function useShiftCalendar(startDate, endDate, enabled = true) {
  return useQuery({
    queryKey: ["shift-assignments", "calendar", startDate, endDate],
    queryFn: () => getShiftCalendar(startDate, endDate),
    enabled: enabled && Boolean(startDate) && Boolean(endDate),
  });
}

export function useMyShiftCalendar(startDate, endDate, enabled = true) {
  return useQuery({
    queryKey: ["shift-assignments", "calendar", "mine", startDate, endDate],
    queryFn: () => getMyShiftCalendar(startDate, endDate),
    enabled: enabled && Boolean(startDate) && Boolean(endDate),
  });
}

export function useEmployeeShiftCalendar(employeeId, startDate, endDate, enabled = true) {
  return useQuery({
    queryKey: ["shift-assignments", "calendar", employeeId, startDate, endDate],
    queryFn: () => getEmployeeShiftCalendar(employeeId, startDate, endDate),
    enabled: enabled && Boolean(employeeId) && Boolean(startDate) && Boolean(endDate),
  });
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
export function useUpdateShiftAssignment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ assignmentId, assignment }) => updateShiftAssignment(assignmentId, assignment),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-assignments"] }),
  });
}

export function useCancelShiftAssignment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: cancelShiftAssignment,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-assignments"] }),
  });
}

export function useCreateShiftTemplate() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createShiftTemplate,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-templates"] }),
  });
}

export function useUpdateShiftTemplate() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ shiftId, template }) => updateShiftTemplate(shiftId, template),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-templates"] }),
  });
}

export function useDeactivateShiftTemplate() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deactivateShiftTemplate,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-templates"] }),
  });
}

export function useShiftAssignmentHistory(enabled = true) {
  return useQuery({
    queryKey: ["shift-assignments", "history"],
    queryFn: getShiftAssignmentHistory,
    enabled,
  });
}

export function useShiftReportSummary(enabled = true) {
  return useQuery({
    queryKey: ["shift-report-summary"],
    queryFn: getShiftReportSummary,
    enabled,
  });
}

export function useCreateBulkShiftAssignments() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createBulkShiftAssignments,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["shift-assignments"] }),
  });
}
