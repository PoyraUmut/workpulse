import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  approvePayroll,
  createPayroll,
  getPayrolls,
  getMyPayrolls,
  payPayroll,
  getPayrollPeriod,
  closePayrollPeriod,
  getEmployeeSalaryHistory,
  createEmployeeSalaryHistory,
  getPayrollAdjustments,
  createPayrollAdjustment,
  approvePayrollAdjustment,
  rejectPayrollAdjustment,
  getEmployeePayrollProfile,
  updateEmployeePayrollProfile,
} from "../api/payrollApi";

export function usePayrolls(enabled = true) {
  return useQuery({
    queryKey: ["payrolls"],
    queryFn: getPayrolls,
    enabled,
  });
}

export function useMyPayrolls(enabled = true) {
  return useQuery({
    queryKey: ["my-payrolls"],
    queryFn: getMyPayrolls,
    enabled,
  });
}

export function useCreatePayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createPayroll,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
      const [year, month] = variables.payrollPeriod.split("-").map(Number);
      queryClient.invalidateQueries({ queryKey: ["payroll-period", year, month] });
    },
  });
}

export function useApprovePayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: approvePayroll,
    onSuccess: (payroll) => {
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
      const [year, month] = payroll.payrollPeriod.split("-").map(Number);
      queryClient.invalidateQueries({ queryKey: ["payroll-period", year, month] });
    },
  });
}

export function usePayPayroll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: payPayroll,
    onSuccess: (payroll) => {
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
      const [year, month] = payroll.payrollPeriod.split("-").map(Number);
      queryClient.invalidateQueries({ queryKey: ["payroll-period", year, month] });
    },
  });
}

export function usePayrollPeriod(year, month, enabled = true) {
  return useQuery({
    queryKey: ["payroll-period", year, month],
    queryFn: () => getPayrollPeriod(year, month),
    enabled,
  });
}

export function useClosePayrollPeriod() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ year, month }) => closePayrollPeriod(year, month),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
      queryClient.invalidateQueries({ queryKey: ["payroll-period", variables.year, variables.month] });
    },
  });
}

export function useEmployeeSalaryHistory(employeeId, enabled = true) {
  return useQuery({
    queryKey: ["salary-history", employeeId],
    queryFn: () => getEmployeeSalaryHistory(employeeId),
    enabled: enabled && Boolean(employeeId),
  });
}

export function useCreateEmployeeSalaryHistory() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ employeeId, entry }) => createEmployeeSalaryHistory(employeeId, entry),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["salary-history", variables.employeeId] });
      queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });
}

export function usePayrollAdjustments(payrollId, enabled = true) {
  return useQuery({
    queryKey: ["payroll-adjustments", payrollId],
    queryFn: () => getPayrollAdjustments(payrollId),
    enabled: enabled && Boolean(payrollId),
  });
}

export function useCreatePayrollAdjustment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ payrollId, adjustment }) => createPayrollAdjustment(payrollId, adjustment),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["payroll-adjustments", variables.payrollId] });
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
    },
  });
}

export function useApprovePayrollAdjustment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: approvePayrollAdjustment,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["payroll-adjustments"] });
      queryClient.invalidateQueries({ queryKey: ["payrolls"] });
    },
  });
}

export function useRejectPayrollAdjustment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: rejectPayrollAdjustment,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["payroll-adjustments"] }),
  });
}

export function useEmployeePayrollProfile(employeeId, enabled = true) {
  return useQuery({
    queryKey: ["employee-payroll-profile", employeeId],
    queryFn: () => getEmployeePayrollProfile(employeeId),
    enabled: enabled && Boolean(employeeId),
  });
}

export function useUpdateEmployeePayrollProfile() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: updateEmployeePayrollProfile,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["employee-payroll-profile", variables.employeeId] });
    },
  });
}
