import { api } from "../../../lib/axios";

export async function getPayrolls() {
  const response = await api.get("/api/v1/payrolls", {
    params: { page: 0, size: 100, sort: "payrollPeriod,desc" },
  });
  return response.data;
}

export async function getMyPayrolls() {
  const response = await api.get("/api/v1/payrolls/mine", {
    params: { page: 0, size: 100, sort: "payrollPeriod,desc" },
  });
  return response.data;
}

export async function createPayroll(payroll) {
  const response = await api.post("/api/v1/payrolls", payroll);
  return response.data;
}

export async function approvePayroll(payrollId) {
  const response = await api.post(`/api/v1/payrolls/${payrollId}/approve`);
  return response.data;
}

export async function payPayroll(payrollId) {
  const response = await api.post(`/api/v1/payrolls/${payrollId}/pay`);
  return response.data;
}

export async function getPayrollPeriod(year, month) {
  const response = await api.get(`/api/v1/payrolls/periods/${year}/${month}`);
  return response.data;
}

export async function closePayrollPeriod(year, month) {
  const response = await api.post(`/api/v1/payrolls/periods/${year}/${month}/close`);
  return response.data;
}

export async function getEmployeeSalaryHistory(employeeId) {
  const response = await api.get(`/api/v1/payrolls/employees/${employeeId}/salary-history`);
  return response.data;
}

export async function createEmployeeSalaryHistory(employeeId, entry) {
  const response = await api.post(`/api/v1/payrolls/employees/${employeeId}/salary-history`, entry);
  return response.data;
}

export async function getPayrollAdjustments(payrollId) {
  const response = await api.get(`/api/v1/payrolls/${payrollId}/adjustments`);
  return response.data;
}

export async function createPayrollAdjustment(payrollId, adjustment) {
  const response = await api.post(`/api/v1/payrolls/${payrollId}/adjustments`, adjustment);
  return response.data;
}

export async function approvePayrollAdjustment(adjustmentId) {
  const response = await api.post(`/api/v1/payrolls/adjustments/${adjustmentId}/approve`);
  return response.data;
}

export async function rejectPayrollAdjustment(adjustmentId) {
  const response = await api.post(`/api/v1/payrolls/adjustments/${adjustmentId}/reject`);
  return response.data;
}

export async function getEmployeePayrollProfile(employeeId) {
  const response = await api.get(`/api/v1/payrolls/employees/${employeeId}/profile`);
  return response.data;
}

export async function updateEmployeePayrollProfile({ employeeId, profile }) {
  const response = await api.put(`/api/v1/payrolls/employees/${employeeId}/profile`, profile);
  return response.data;
}
