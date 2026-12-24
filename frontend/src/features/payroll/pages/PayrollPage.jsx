import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import { useEmployees } from "../../employee/hooks/useEmployees";
import {
  useApprovePayroll,
  useCreatePayroll,
  usePayPayroll,
  usePayrolls,
} from "../hooks/usePayrolls";

function readRoleFromToken(token) {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(payload);
    const normalized = decoded.padEnd(Math.ceil(decoded.length / 4) * 4, "=");
    return JSON.parse(normalized).role ?? null;
  } catch {
    return null;
  }
}

function formatMoney(value) {
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: "TRY",
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));
}

function formatPeriod(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", { month: "long", year: "numeric" })
    .format(new Date(`${value}T00:00:00`));
}

export default function PayrollPage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const isAdmin = role === "ADMIN";
  const payrollsQuery = usePayrolls(isAdmin);
  const employeesQuery = useEmployees(isAdmin);
  const createPayroll = useCreatePayroll();
  const approvePayroll = useApprovePayroll();
  const payPayroll = usePayPayroll();

  const [employeeId, setEmployeeId] = useState("");
  const [payrollPeriod, setPayrollPeriod] = useState(new Date().toISOString().slice(0, 7) + "-01");
  const [baseSalary, setBaseSalary] = useState("");
  const [overtimePayment, setOvertimePayment] = useState("0");
  const [bonus, setBonus] = useState("0");
  const [deduction, setDeduction] = useState("0");

  const payrolls = payrollsQuery.data?.content ?? [];
  const employees = employeesQuery.data?.content ?? [];

  const submit = (event) => {
    event.preventDefault();
    createPayroll.mutate(
      {
        employeeId,
        payrollPeriod,
        baseSalary: Number(baseSalary),
        overtimePayment: Number(overtimePayment),
        bonus: Number(bonus),
        deduction: Number(deduction),
      },
      {
        onSuccess: () => {
          setEmployeeId("");
          setBaseSalary("");
          setOvertimePayment("0");
          setBonus("0");
          setDeduction("0");
        },
      }
    );
  };

  if (!isAdmin) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center">
        <h1 className="text-xl font-semibold text-slate-800">Bordro erişimi kısıtlı</h1>
        <p className="mt-2 text-sm text-slate-500">Maaş ve bordro bilgilerine yalnızca organizasyon yöneticileri erişebilir.</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Bordro Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">Aylık bordroları oluşturun, onaylayın ve ödeme durumlarını takip edin.</p>
      </header>

      <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="font-semibold text-slate-800">Yeni bordro oluştur</h2>
        <div className="grid gap-4 md:grid-cols-3">
          <label className="space-y-1 text-sm text-slate-600">
            <span>Çalışan</span>
            <select required value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
              <option value="">Çalışan seçin</option>
              {employees.filter((employee) => employee.status === "ACTIVE").map((employee) => (
                <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>
              ))}
            </select>
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Bordro dönemi</span>
            <input required type="date" value={payrollPeriod} onChange={(event) => setPayrollPeriod(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Temel ücret (₺)</span>
            <input required min="0" step="0.01" type="number" value={baseSalary} onChange={(event) => setBaseSalary(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Fazla mesai ödemesi (₺)</span>
            <input required min="0" step="0.01" type="number" value={overtimePayment} onChange={(event) => setOvertimePayment(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Prim / bonus (₺)</span>
            <input required min="0" step="0.01" type="number" value={bonus} onChange={(event) => setBonus(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Kesinti (₺)</span>
            <input required min="0" step="0.01" type="number" value={deduction} onChange={(event) => setDeduction(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
        </div>
        <p className="text-xs text-slate-500">Onaylanmış fazla mesai süresi seçilen ay için otomatik kaydedilir. Ödeme tutarı, kurumun mesai ücret politikası henüz tanımlanmadığı için yönetici tarafından girilir.</p>
        {createPayroll.error ? <p role="alert" className="text-sm text-red-700">{createPayroll.error.response?.data?.message ?? "Bordro oluşturulamadı."}</p> : null}
        <button type="submit" disabled={createPayroll.isPending || !employeeId || !baseSalary} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50">
          {createPayroll.isPending ? "Oluşturuluyor..." : "Bordro oluştur"}
        </button>
      </form>

      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">Bordro kayıtları</h2>
          <span className="text-sm text-slate-500">{payrolls.length} kayıt</span>
        </div>
        {payrollsQuery.isLoading || employeesQuery.isLoading ? (
          <div className="h-36 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : payrollsQuery.error ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">{payrollsQuery.error.response?.data?.message ?? "Bordrolar yüklenemedi."}</div>
        ) : payrolls.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Henüz bordro kaydı bulunmuyor.</div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[900px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3">Çalışan</th>
                  <th className="px-5 py-3">Dönem</th>
                  <th className="px-5 py-3">Temel ücret</th>
                  <th className="px-5 py-3">Onaylı mesai</th>
                  <th className="px-5 py-3">Mesai ödemesi</th>
                  <th className="px-5 py-3">Net ücret</th>
                  <th className="px-5 py-3">Durum</th>
                  <th className="px-5 py-3">İşlem</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {payrolls.map((payroll) => (
                  <tr key={payroll.id}>
                    <td className="px-5 py-4 font-medium text-slate-800">{payroll.employeeName}</td>
                    <td className="px-5 py-4 text-slate-600">{formatPeriod(payroll.payrollPeriod)}</td>
                    <td className="px-5 py-4 text-slate-600">{formatMoney(payroll.baseSalary)}</td>
                    <td className="px-5 py-4 text-slate-600">{payroll.approvedOvertimeMinutes ?? 0} dk</td>
                    <td className="px-5 py-4 text-slate-600">{formatMoney(payroll.overtimePayment)}</td>
                    <td className="px-5 py-4 font-semibold text-slate-800">{formatMoney(payroll.netSalary)}</td>
                    <td className="px-5 py-4"><span className={`rounded-full px-3 py-1 text-xs font-semibold ${payroll.status === "PAID" ? "bg-emerald-50 text-emerald-700" : payroll.status === "APPROVED" ? "bg-blue-50 text-blue-700" : "bg-amber-50 text-amber-700"}`}>{payroll.status === "PAID" ? "Ödendi" : payroll.status === "APPROVED" ? "Onaylandı" : "Bekliyor"}</span></td>
                    <td className="px-5 py-4">
                      {payroll.status === "PENDING" ? <button type="button" onClick={() => approvePayroll.mutate(payroll.id)} disabled={approvePayroll.isPending} className="rounded-md bg-blue-600 px-3 py-1.5 text-xs font-semibold text-white disabled:opacity-50">Onayla</button> : payroll.status === "APPROVED" ? <button type="button" onClick={() => payPayroll.mutate(payroll.id)} disabled={payPayroll.isPending} className="rounded-md bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white disabled:opacity-50">Ödendi işaretle</button> : <span className="text-xs text-slate-400">{payroll.paymentDate ?? "—"}</span>}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
