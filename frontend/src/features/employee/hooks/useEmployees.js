import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createEmployee,
  getDepartments,
  getBranches,
  getEmployee,
  getEmployees,
  getMyTeam,
  updateEmployee,
  offboardEmployee,
  resendEmployeeInvitation,
  rehireEmployee,
  getEmploymentPeriods,
  getAssignmentHistory,
} from "../api/employeeApi";

export function useEmployees(enabled = true) {
  return useQuery({
    queryKey: ["employees"],
    queryFn: getEmployees,
    enabled,
  });
}

export function useEmployee(id, enabled = true) {
  return useQuery({
    queryKey: ["employees", id],
    queryFn: () => getEmployee(id),
    enabled: enabled && Boolean(id),
  });
}

export function useBranches(enabled = true) {
  return useQuery({ queryKey: ["branches"], queryFn: getBranches, enabled });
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

export function useOffboardEmployee() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: offboardEmployee,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["employees"] });
      queryClient.invalidateQueries({ queryKey: ["employees", variables.id, "employment-periods"] });
      queryClient.invalidateQueries({ queryKey: ["employees", variables.id, "assignments"] });
    },
  });
}

export function useUpdateEmployee() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: updateEmployee,
    onSuccess: (employee) => {
      queryClient.setQueryData(["employees", employee.id], employee);
      queryClient.invalidateQueries({ queryKey: ["employees"] });
      queryClient.invalidateQueries({ queryKey: ["employees", employee.id, "assignments"] });
    },
  });
}

export function useMyTeam(enabled = true) {
  return useQuery({ queryKey: ["my-team"], queryFn: getMyTeam, enabled });
}

export function useResendEmployeeInvitation() {
  return useMutation({ mutationFn: resendEmployeeInvitation });
}

export function useRehireEmployee() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: rehireEmployee,
    onSuccess: (employee) => {
      queryClient.setQueryData(["employees", employee.id], employee);
      queryClient.invalidateQueries({ queryKey: ["employees"] });
      queryClient.invalidateQueries({ queryKey: ["employees", employee.id, "employment-periods"] });
      queryClient.invalidateQueries({ queryKey: ["employees", employee.id, "assignments"] });
    },
  });
}

export function useEmployeeAssignmentHistory(id, enabled = true) {
  return useQuery({
    queryKey: ["employees", id, "assignments"],
    queryFn: () => getAssignmentHistory(id),
    enabled: enabled && Boolean(id),
  });
}

export function useEmployeeEmploymentPeriods(id, enabled = true) {
  return useQuery({
    queryKey: ["employees", id, "employment-periods"],
    queryFn: () => getEmploymentPeriods(id),
    enabled: enabled && Boolean(id),
  });
}
