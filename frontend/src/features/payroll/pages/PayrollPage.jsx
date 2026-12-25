import { useEffect, useMemo, useState } from "react";
import { useSelector } from "react-redux";

import { useEmployees } from "../../employee/hooks/useEmployees";
import {
  useApprovePayroll,
  useCreatePayroll,
  usePayPayroll,
  usePayrolls,
  useMyPayrolls,
  usePayrollPeriod,
  useClosePayrollPeriod,
  useEmployeeSalaryHistory,
  useCreateEmployeeSalaryHistory,
  usePayrollAdjustments,
  useCreatePayrollAdjustment,
  useApprovePayrollAdjustment,
  useRejectPayrollAdjustment,
  useEmployeePayrollProfile,
  useUpdateEmployeePayrollProfile,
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


function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (character) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;",
  })[character]);
}

function printPayslip(payroll) {
  const printWindow = window.open("", "_blank", "width=900,height=900");
  if (!printWindow) return;
  const components = (payroll.components ?? []).map((component) => `
    <tr><td>${escapeHtml(component.label)}</td><td class="amount">${component.type === "DEDUCTION" ? "−" : ""}${escapeHtml(formatMoney(component.amount))}</td></tr>
  `).join("");
  printWindow.document.write(`
    <!doctype html><html lang="tr"><head><meta charset="utf-8">
    <title>${escapeHtml(formatPeriod(payroll.payrollPeriod))} bordro</title>
    <style>
      body{font-family:Arial,sans-serif;color:#172033;margin:40px}
      h1{font-size:24px;margin:0 0 8px}.muted{color:#64748b;font-size:13px}
      table{width:100%;border-collapse:collapse;margin-top:28px}
      td{padding:12px 8px;border-bottom:1px solid #e2e8f0;font-size:14px}
      .amount{text-align:right;font-weight:600}
      .totals{margin-top:24px;display:flex;justify-content:space-between;border-top:1px solid #cbd5e1;padding-top:16px}
      .net{font-size:24px;font-weight:700}@media print{body{margin:16mm}}
    </style></head><body>
      <h1>WorkPulse · Bordro pusulası</h1>
      <p class="muted">${escapeHtml(payroll.employeeName)} · ${escapeHtml(formatPeriod(payroll.payrollPeriod))}</p>
      <table><tbody>${components}</tbody></table>
      <div class="totals"><span>Brüt toplam</span><strong>${escapeHtml(formatMoney(payroll.grossSalary))}</strong></div>
      <div class="totals"><span>Net ödeme</span><strong class="net">${escapeHtml(formatMoney(payroll.netSalary))}</strong></div>
      <p class="muted">Durum: ${escapeHtml(payroll.status)} · Ödeme tarihi: ${escapeHtml(payroll.paymentDate ?? "Henüz ödenmedi")}</p>
    </body></html>
  `);
  printWindow.document.close();
  printWindow.focus();
  printWindow.print();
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
  const isEmployee = role === "EMPLOYEE" || role === "MANAGER";
  const adminPayrollsQuery = usePayrolls(isAdmin);
  const myPayrollsQuery = useMyPayrolls(isEmployee);
  const payrollsQuery = isAdmin ? adminPayrollsQuery : myPayrollsQuery;
  const employeesQuery = useEmployees(isAdmin);
  const createPayroll = useCreatePayroll();
  const approvePayroll = useApprovePayroll();
  const payPayroll = usePayPayroll();

  const [employeeId, setEmployeeId] = useState("");
  const [payrollPeriod, setPayrollPeriod] = useState(new Date().toISOString().slice(0, 7) + "-01");
  const [baseSalary, setBaseSalary] = useState("");
  const [overtimePayment, setOvertimePayment] = useState("0");
  const [bonus, setBonus] = useState("0");
  const [mealAllowance, setMealAllowance] = useState("0");
  const [transportAllowance, setTransportAllowance] = useState("0");
  const [deduction, setDeduction] = useState("0");
  const [payrollWorkedDays, setPayrollWorkedDays] = useState("30");
  const [salaryEffectiveFrom, setSalaryEffectiveFrom] = useState(new Date().toISOString().slice(0, 10));
  const [salaryAmount, setSalaryAmount] = useState("");
  const [salaryReason, setSalaryReason] = useState("");
  const [expandedPayrollId, setExpandedPayrollId] = useState(null);
  const payrollProfileQuery = useEmployeePayrollProfile(employeeId, isAdmin);
  const updatePayrollProfile = useUpdateEmployeePayrollProfile();
  const [profileInsuranceType, setProfileInsuranceType] = useState("STANDARD_4A");
  const [profileIncentive, setProfileIncentive] = useState("NONE");
  const [profileMealType, setProfileMealType] = useState("CASH");
  const [profileTransportType, setProfileTransportType] = useState("CASH");
  const [profileWorkedDays, setProfileWorkedDays] = useState("30");
  const [profileMinimumWageExemption, setProfileMinimumWageExemption] = useState(true);
  const [previousEmployerTaxYear, setPreviousEmployerTaxYear] = useState("");
  const [previousEmployerTaxBase, setPreviousEmployerTaxBase] = useState("0");
  const [previousEmployerTaxWithheld, setPreviousEmployerTaxWithheld] = useState("0");
  const [adjustmentType, setAdjustmentType] = useState("EARNING");
  const [adjustmentAmount, setAdjustmentAmount] = useState("");
  const [adjustmentReason, setAdjustmentReason] = useState("");
  const adjustmentsQuery = usePayrollAdjustments(expandedPayrollId, isAdmin);
  const createAdjustment = useCreatePayrollAdjustment();
  const approveAdjustment = useApprovePayrollAdjustment();
  const rejectAdjustment = useRejectPayrollAdjustment();
  const salaryHistoryQuery = useEmployeeSalaryHistory(employeeId, isAdmin);
  const createSalaryHistory = useCreateEmployeeSalaryHistory();
  const [periodYear, periodMonth] = payrollPeriod.split("-").map(Number);
  const periodQuery = usePayrollPeriod(periodYear, periodMonth, isAdmin);
  const closePeriod = useClosePayrollPeriod();

  const payrolls = payrollsQuery.data?.content ?? [];
  const expandedPayroll = payrolls.find((payroll) => payroll.id === expandedPayrollId);
  const employees = employeesQuery.data?.content ?? [];
  const selectedEmployee = employees.find((employee) => employee.id === employeeId);
  useEffect(() => {
    const profile = payrollProfileQuery.data;
    if (profile) {
      setProfileInsuranceType(profile.insuranceType);
      setProfileIncentive(profile.employerIncentive);
      setProfileMealType(profile.mealPaymentType);
      setProfileTransportType(profile.transportPaymentType);
      setProfileWorkedDays(String(profile.workedDays));
      setProfileMinimumWageExemption(profile.minimumWageExemptionEnabled !== false);
      setPayrollWorkedDays(String(profile.workedDays));
      setPreviousEmployerTaxYear(profile.previousEmployerTaxYear ? String(profile.previousEmployerTaxYear) : "");
      setPreviousEmployerTaxBase(String(profile.previousEmployerCumulativeTaxBase ?? 0));
      setPreviousEmployerTaxWithheld(String(profile.previousEmployerTaxWithheldBeforeExemption ?? 0));
    }
  }, [payrollProfileQuery.data]);
  const payrollAmounts = {
    base: Math.round((Number(baseSalary || 0) * Number(payrollWorkedDays || 0) / 30) * 100) / 100,
    overtime: Number(overtimePayment || 0),
    bonus: Number(bonus || 0),
    mealAllowance: Number(mealAllowance || 0),
    transportAllowance: Number(transportAllowance || 0),
    deduction: Number(deduction || 0),
  };
  const grossPreview = payrollAmounts.base + payrollAmounts.overtime + payrollAmounts.bonus + payrollAmounts.mealAllowance + payrollAmounts.transportAllowance;
  const netPreview = grossPreview - payrollAmounts.deduction;
  const hasInvalidPrecision = [baseSalary, overtimePayment, bonus, mealAllowance, transportAllowance, deduction]
    .some((value) => (value.split(".")[1] ?? "").length > 2);
  const invalidPayrollAmounts = Object.values(payrollAmounts).some((value) => !Number.isFinite(value) || value < 0)
    || hasInvalidPrecision
    || !Number.isInteger(Number(payrollWorkedDays)) || Number(payrollWorkedDays) < 0 || Number(payrollWorkedDays) > 30
    || payrollAmounts.deduction > grossPreview;

  const submitAdjustment = (event) => {
    event.preventDefault();
    createAdjustment.mutate({
      payrollId: expandedPayrollId,
      adjustment: {
        type: adjustmentType,
        amount: Number(adjustmentAmount),
        reason: adjustmentReason.trim(),
      },
    }, {
      onSuccess: () => {
        setAdjustmentAmount("");
        setAdjustmentReason("");
      },
    });
  };

  const submitSalaryHistory = (event) => {
    event.preventDefault();
    createSalaryHistory.mutate({
      employeeId,
      entry: {
        effectiveFrom: salaryEffectiveFrom,
        salary: Number(salaryAmount),
        reason: salaryReason.trim(),
      },
    }, {
      onSuccess: () => {
        setSalaryAmount("");
        setSalaryReason("");
      },
    });
  };

  const submit = (event) => {
    event.preventDefault();
    createPayroll.mutate(
      {
        employeeId,
        payrollPeriod,
        workedDays: Number(payrollWorkedDays),
        baseSalary: Number(baseSalary),
        overtimePayment: Number(overtimePayment),
        bonus: Number(bonus),
        mealAllowance: Number(mealAllowance),
        transportAllowance: Number(transportAllowance),
        deduction: Number(deduction),
      },
      {
        onSuccess: () => {
          setEmployeeId("");
          setBaseSalary("");
          setOvertimePayment("0");
          setBonus("0");
          setMealAllowance("0");
          setTransportAllowance("0");
          setDeduction("0");
          setPayrollWorkedDays("30");
        },
      }
    );
  };

  if (!isAdmin && isEmployee) {
    return (
      <div className="space-y-6">
        <header>
          <h1 className="text-2xl font-semibold text-slate-800">Bordrom</h1>
          <p className="mt-1 text-sm text-slate-500">Yalnızca size ait bordro ve ödeme bilgileri.</p>
        </header>
        {payrollsQuery.isLoading ? (
          <div className="h-36 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : payrollsQuery.error ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">{payrollsQuery.error.response?.data?.message ?? "Bordrolar yüklenemedi."}</div>
        ) : payrolls.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Henüz adınıza oluşturulmuş bir bordro bulunmuyor.</div>
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {payrolls.map((payroll) => (
              <article key={payroll.id} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="font-semibold text-slate-800">{formatPeriod(payroll.payrollPeriod)}</h2>
                    <p className="mt-1 text-xs text-slate-500">Bordro dönemi</p>
                  </div>
                  <span className={`rounded-full px-3 py-1 text-xs font-semibold ${payroll.status === "PAID" ? "bg-emerald-50 text-emerald-700" : payroll.status === "APPROVED" ? "bg-blue-50 text-blue-700" : "bg-amber-50 text-amber-700"}`}>{payroll.status === "PAID" ? "Ödendi" : payroll.status === "APPROVED" ? "Onaylandı" : "Onay bekliyor"}</span>
                </div>
                <div className="space-y-3 text-sm">
                  <div className="space-y-2">
                    {(payroll.components ?? []).map((component) => (
                      <div key={component.code} className="flex items-center justify-between gap-3">
                        <div>
                          <p className="font-medium text-slate-700">{component.label}</p>
                          {component.code === "OVERTIME" ? <p className="text-xs text-slate-400">{payroll.approvedOvertimeMinutes ?? 0} dakika onaylı mesai</p> : null}
                        </div>
                        <p className={component.type === "DEDUCTION" ? "font-medium text-rose-700" : "font-medium text-slate-800"}>
                          {component.type === "DEDUCTION" ? "−" : ""}{formatMoney(component.amount)}
                        </p>
                      </div>
                    ))}
                  </div>
                  <div className="flex items-center justify-between border-t border-slate-100 pt-3">
                    <p className="font-medium text-slate-600">Toplam kazanç / brüt</p>
                    <p className="font-semibold text-slate-800">{formatMoney(payroll.grossSalary)}</p>
                  </div>
                  <div className="flex items-center justify-between">
                    <p className="text-slate-500">Ödeme tarihi</p>
                    <p className="font-medium text-slate-800">{payroll.paymentDate ?? "Henüz ödenmedi"}</p>
                  </div>
                </div>
                <div className="border-t border-slate-100 pt-4">
                  <p className="text-sm text-slate-500">Net ücret</p>
                  <p className="mt-1 text-2xl font-bold text-slate-900">{formatMoney(payroll.netSalary)}</p>
                  <button type="button" onClick={() => printPayslip(payroll)} className="mt-3 rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50">Yazdır / PDF kaydet</button>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    );
  }

  if (!isAdmin) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center">
        <h1 className="text-xl font-semibold text-slate-800">Bordro erişimi kısıtlı</h1>
        <p className="mt-2 text-sm text-slate-500">Bu alana erişim yetkiniz bulunmuyor.</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Bordro Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">Aylık bordroları oluşturun, onaylayın ve ödeme durumlarını takip edin.</p>
      </header>

      <section className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div>
          <h2 className="font-semibold text-slate-800">Dönem kapanışı · {formatPeriod(payrollPeriod)}</h2>
          {periodQuery.isLoading ? (
            <p className="mt-1 text-sm text-slate-500">Dönem durumu yükleniyor...</p>
          ) : periodQuery.error ? (
            <p role="alert" className="mt-1 text-sm text-red-700">{periodQuery.error.response?.data?.message ?? "Dönem durumu yüklenemedi."}</p>
          ) : (
            <p className="mt-1 text-sm text-slate-500">
              {periodQuery.data?.status === "CLOSED" ? "Dönem kapatıldı" : "Açık dönem"} · {periodQuery.data?.paidCount ?? 0}/{periodQuery.data?.payrollCount ?? 0} bordro ödendi
            </p>
          )}
          {periodQuery.data?.status === "CLOSED" && periodQuery.data?.closedAt ? (
            <p className="mt-1 text-xs text-slate-400">Kapanış: {new Date(periodQuery.data.closedAt).toLocaleString("tr-TR")}</p>
          ) : null}
          {closePeriod.error ? <p role="alert" className="mt-2 text-sm text-red-700">{closePeriod.error.response?.data?.message ?? "Dönem kapatılamadı."}</p> : null}
        </div>
        {periodQuery.data?.status === "CLOSED" ? (
          <span className="rounded-full bg-slate-100 px-3 py-2 text-sm font-semibold text-slate-700">Kapalı</span>
        ) : (
          <button
            type="button"
            onClick={() => closePeriod.mutate({ year: periodYear, month: periodMonth })}
            disabled={closePeriod.isPending || !periodQuery.data?.payrollCount || periodQuery.data?.paidCount !== periodQuery.data?.payrollCount}
            className="rounded-lg bg-slate-800 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-40"
          >
            {closePeriod.isPending ? "Kapatılıyor..." : "Dönemi kapat"}
          </button>
        )}
      </section>


      {employeeId ? (
        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div>
            <h2 className="font-semibold text-slate-800">Yasal bordro profili · {selectedEmployee?.firstName} {selectedEmployee?.lastName}</h2>
            <p className="mt-1 text-sm text-slate-500">SGK statüsü, teşvik ve yan hakların ödeme biçimi bu çalışanın yasal hesaplamasını etkiler. Teşvik seçimini yalnızca uygunluk doğrulandıysa yapın.</p>
          </div>
          {payrollProfileQuery.isLoading ? <p className="text-sm text-slate-500">Profil yükleniyor...</p> : null}
          <div className="grid gap-3 md:grid-cols-3">
            <label className="space-y-1 text-sm text-slate-600"><span>Sigortalılık</span><select value={profileInsuranceType} onChange={(event) => setProfileInsuranceType(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5"><option value="STANDARD_4A">Standart 4A</option><option value="SOCIAL_SECURITY_SUPPORT">SGDP (emekli çalışan)</option></select></label>
            <label className="space-y-1 text-sm text-slate-600"><span>İşveren teşviki</span><select value={profileIncentive} onChange={(event) => setProfileIncentive(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5"><option value="NONE">Teşvik yok</option><option value="TWO_POINT">2 puan indirim</option><option value="FIVE_POINT_MANUFACTURING">İmalat 5 puan</option></select></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Ücretli gün</span><input type="number" min="0" max="30" value={profileWorkedDays} onChange={(event) => setProfileWorkedDays(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Yemek ödeme şekli</span><select value={profileMealType} onChange={(event) => setProfileMealType(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5"><option value="CASH">Nakit</option><option value="MEAL_CARD">Yemek kartı</option><option value="ON_PREMISES">İşyerinde yemek</option></select></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Ulaşım ödeme şekli</span><select value={profileTransportType} onChange={(event) => setProfileTransportType(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5"><option value="CASH">Nakit</option><option value="PUBLIC_TRANSPORT_CARD">Toplu taşıma kartı</option><option value="EMPLOYER_TRANSPORT">İşveren servisi</option></select></label>
            <label className="flex items-center gap-2 text-sm text-slate-600"><input type="checkbox" checked={profileMinimumWageExemption} onChange={(event) => setProfileMinimumWageExemption(event.target.checked)} /> Asgari ücret gelir/damga vergisi istisnası bu işverende uygulansın</label>
            <label className="space-y-1 text-sm text-slate-600"><span>Önceki işveren vergi yılı</span><input type="number" min="2020" max="2100" value={previousEmployerTaxYear} onChange={(event) => setPreviousEmployerTaxYear(event.target.value)} placeholder="Yoksa boş bırakın" className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Önceki işveren kümülatif vergi matrahı (₺)</span><input type="number" min="0" step="0.01" value={previousEmployerTaxBase} onChange={(event) => setPreviousEmployerTaxBase(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Önceki işveren istisna öncesi vergi (₺)</span><input type="number" min="0" step="0.01" value={previousEmployerTaxWithheld} onChange={(event) => setPreviousEmployerTaxWithheld(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
          </div>
          <button type="button" onClick={() => updatePayrollProfile.mutate({ employeeId, profile: { insuranceType: profileInsuranceType, employerIncentive: profileIncentive, mealPaymentType: profileMealType, transportPaymentType: profileTransportType, workedDays: Number(profileWorkedDays), minimumWageExemptionEnabled: profileMinimumWageExemption, previousEmployerTaxYear: previousEmployerTaxYear ? Number(previousEmployerTaxYear) : null, previousEmployerCumulativeTaxBase: Number(previousEmployerTaxBase), previousEmployerTaxWithheldBeforeExemption: Number(previousEmployerTaxWithheld) } })} disabled={updatePayrollProfile.isPending || Number(profileWorkedDays) < 0 || Number(profileWorkedDays) > 30} className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 disabled:opacity-50">{updatePayrollProfile.isPending ? "Kaydediliyor..." : "Yasal profili kaydet"}</button>
          {updatePayrollProfile.error ? <p role="alert" className="text-sm text-red-700">{updatePayrollProfile.error.response?.data?.message ?? "Profil kaydedilemedi."}</p> : null}
        </section>
      ) : null}

      <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <h2 className="font-semibold text-slate-800">Yeni bordro oluştur</h2>
        {periodQuery.data?.status === "CLOSED" ? <p className="text-sm text-amber-700">Seçilen dönem kapalı. Bu döneme yeni bordro eklenemez.</p> : null}
        <div className="grid gap-4 md:grid-cols-3">
          <label className="space-y-1 text-sm text-slate-600">
            <span>Çalışan</span>
            <select required value={employeeId} onChange={(event) => {
              const nextId = event.target.value;
              setEmployeeId(nextId);
              const nextEmployee = employees.find((employee) => employee.id === nextId);
              setBaseSalary(nextEmployee?.salary == null ? "" : String(nextEmployee.salary));
              setSalaryAmount(nextEmployee?.salary == null ? "" : String(nextEmployee.salary));
              setPayrollWorkedDays(payrollProfileQuery.data?.workedDays == null ? "30" : String(payrollProfileQuery.data.workedDays));
            }} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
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
            <span>Ücretli gün (0–30)</span>
            <input required min="0" max="30" step="1" type="number" value={payrollWorkedDays} onChange={(event) => setPayrollWorkedDays(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Aylık brüt temel ücret (₺)</span>
            <input required min="0" step="0.01" type="number" value={baseSalary} readOnly className="w-full rounded-lg border border-slate-300 bg-slate-50 px-3 py-2.5" />
            <span className="block text-xs text-slate-400">Dönem ücret geçmişinden otomatik alınır; aşağıdan yeni ücret tanımlayabilirsiniz.</span>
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
            <span>Yemek yardımı (₺)</span>
            <input required min="0" step="0.01" type="number" value={mealAllowance} onChange={(event) => setMealAllowance(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Yol yardımı (₺)</span>
            <input required min="0" step="0.01" type="number" value={transportAllowance} onChange={(event) => setTransportAllowance(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Kesinti (₺)</span>
            <input required min="0" step="0.01" type="number" value={deduction} onChange={(event) => setDeduction(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
          </label>
        </div>
        <p className="text-xs text-slate-500">Yemek/ulaşım kartları nakit net ödemeye eklenmez; ayni fayda olarak gösterilir. İşyerinde yemek ve işveren servisi için ayrıca nakit tutar girilmez. Ücretli gün sayısına göre aylık temel ücret ve SGK alt/üst sınırları orantılanır. Onaylanmış fazla mesai süresi seçilen ay için otomatik kaydedilir. Vergi, SGK, işsizlik ve damga vergisi kesintileri sunucu tarafında yürürlükteki dönem parametreleriyle hesaplanır. Yan hak istisnaları ödeme biçimine ve çalışılan güne göre uygulanır.</p>
        <div className="rounded-lg border border-slate-200 bg-slate-50 p-4">
          <h3 className="text-sm font-semibold text-slate-800">Brüt tutar önizlemesi</h3>
          <div className="mt-3 grid gap-3 text-sm sm:grid-cols-3">
            <div><p className="text-slate-500">Toplam kazanç / brüt</p><p className="mt-1 font-semibold text-slate-800">{formatMoney(grossPreview)}</p></div>
            <div><p className="text-slate-500">Toplam kesinti</p><p className="mt-1 font-semibold text-slate-800">{formatMoney(payrollAmounts.deduction)}</p></div>
            <div><p className="text-slate-500">Yasal net ödeme</p><p className="mt-1 text-sm font-semibold text-slate-700">Bordro oluşturulunca sunucuda hesaplanır</p></div>
          </div>
          {payrollAmounts.deduction > grossPreview ? <p role="alert" className="mt-3 text-xs text-red-700">Kesinti, toplam kazançtan fazla olamaz.</p> : null}
          {Object.values(payrollAmounts).some((value) => !Number.isFinite(value) || value < 0) ? <p role="alert" className="mt-3 text-xs text-red-700">Tutarlar sıfır veya daha büyük geçerli sayılar olmalıdır.</p> : null}
          {hasInvalidPrecision ? <p role="alert" className="mt-3 text-xs text-red-700">Para tutarları en fazla iki ondalık basamak içerebilir.</p> : null}
        </div>
        {createPayroll.error ? <p role="alert" className="text-sm text-red-700">{createPayroll.error.response?.data?.message ?? "Bordro oluşturulamadı."}</p> : null}
        <button type="submit" disabled={createPayroll.isPending || !employeeId || !baseSalary || invalidPayrollAmounts || periodQuery.data?.status === "CLOSED"} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50">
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
                  <th className="px-5 py-3">Yemek + yol</th>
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
                    <td className="px-5 py-4 text-slate-600">{formatMoney(Number(payroll.mealAllowance ?? 0) + Number(payroll.transportAllowance ?? 0))}</td>
                    <td className="px-5 py-4 font-semibold text-slate-800">{formatMoney(payroll.netSalary)}</td>
                    <td className="px-5 py-4"><span className={`rounded-full px-3 py-1 text-xs font-semibold ${payroll.status === "PAID" ? "bg-emerald-50 text-emerald-700" : payroll.status === "APPROVED" ? "bg-blue-50 text-blue-700" : "bg-amber-50 text-amber-700"}`}>{payroll.status === "PAID" ? "Ödendi" : payroll.status === "APPROVED" ? "Onaylandı" : "Bekliyor"}</span></td>
                    <td className="px-5 py-4">
                      <div className="flex flex-wrap gap-2">
                        {payroll.status === "PENDING" ? <button type="button" onClick={() => approvePayroll.mutate(payroll.id)} disabled={approvePayroll.isPending} className="rounded-md bg-blue-600 px-3 py-1.5 text-xs font-semibold text-white disabled:opacity-50">Onayla</button> : payroll.status === "APPROVED" ? <button type="button" onClick={() => payPayroll.mutate(payroll.id)} disabled={payPayroll.isPending} className="rounded-md bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white disabled:opacity-50">Ödendi işaretle</button> : <span className="text-xs text-slate-400">{payroll.paymentDate ?? "—"}</span>}
                        <button type="button" onClick={() => setExpandedPayrollId((current) => current === payroll.id ? null : payroll.id)} className="rounded-md border border-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700">{expandedPayrollId === payroll.id ? "Düzeltmeyi kapat" : "Düzeltmeler"}</button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {expandedPayrollId ? (
          <div className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            {expandedPayroll?.statutory ? (
              <section className="space-y-3 rounded-lg border border-slate-200 p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h3 className="font-semibold text-slate-800">Yasal bordro hesap dökümü</h3>
                  <span className="text-xs text-slate-500">{expandedPayroll.statutory.workedDays}/30 ücretli gün</span>
                </div>
                <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                  <div><p className="text-xs text-slate-500">Ayni yemek/ulaşım faydası</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.nonCashBenefits)}</p></div>
                  <div><p className="text-xs text-slate-500">SGK prime esas kazanç</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.sgkBase)}</p></div>
                  <div><p className="text-xs text-slate-500">Gelir vergisi matrahı</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.incomeTaxBase)}</p></div>
                  <div><p className="text-xs text-slate-500">Kümülatif vergi matrahı</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.cumulativeIncomeTaxBase)}</p></div>
                  <div><p className="text-xs text-slate-500">SGK işçi primi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.employeeSgk)}</p></div>
                  <div><p className="text-xs text-slate-500">İşsizlik işçi primi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.employeeUnemployment)}</p></div>
                  <div><p className="text-xs text-slate-500">Gelir vergisi (istisna öncesi)</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.incomeTaxBeforeExemption)}</p></div>
                  <div><p className="text-xs text-slate-500">Asgari ücret gelir vergisi istisnası</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.minimumWageIncomeTaxExemption)}</p></div>
                  <div><p className="text-xs text-slate-500">Ödenecek gelir vergisi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.incomeTax)}</p></div>
                  <div><p className="text-xs text-slate-500">Damga vergisi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.stampTax)}</p></div>
                  <div><p className="text-xs text-slate-500">İşveren SGK primi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.employerSgk)}</p></div>
                  <div><p className="text-xs text-slate-500">İşveren işsizlik primi</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.employerUnemployment)}</p></div>
                  <div><p className="text-xs text-slate-500">İşveren prim teşviki</p><p className="font-semibold">{formatMoney(expandedPayroll.statutory.employerIncentiveAmount)}</p></div>
                </div>
                <div className="flex items-center justify-between border-t border-slate-100 pt-3">
                  <span className="font-semibold text-slate-700">Toplam işveren maliyeti</span>
                  <span className="text-lg font-bold text-slate-900">{formatMoney(expandedPayroll.statutory.employerTotalCost)}</span>
                </div>
              </section>
            ) : (
              <p className="rounded-lg bg-amber-50 p-3 text-sm text-amber-800">Bu bordro yasal hesaplama öncesinde oluşturulmuş; geçmişe dönük yasal döküm bulunmuyor.</p>
            )}
            <div>
              <h3 className="font-semibold text-slate-800">Bordro düzeltmeleri</h3>
              <p className="mt-1 text-sm text-slate-500">Açık ve bekleyen bordroya onaylanan düzeltme aynı döneme uygulanır. Ödenmiş veya kapalı dönem düzeltmeleri sonraki açık döneme aktarılır; eski bordro değiştirilmez.</p>
            </div>
            {adjustmentsQuery.isLoading ? <p className="text-sm text-slate-500">Düzeltmeler yükleniyor...</p> : (adjustmentsQuery.data ?? []).length === 0 ? <p className="text-sm text-slate-500">Henüz düzeltme kaydı yok.</p> : (
              <div className="overflow-x-auto"><table className="w-full min-w-[650px] text-left text-sm">
                <thead className="bg-slate-50 text-xs uppercase text-slate-500"><tr><th className="px-4 py-2">Tür</th><th className="px-4 py-2">Tutar</th><th className="px-4 py-2">Uygulanacağı dönem</th><th className="px-4 py-2">Açıklama</th><th className="px-4 py-2">Durum</th><th className="px-4 py-2">İşlem</th></tr></thead>
                <tbody className="divide-y divide-slate-100">{(adjustmentsQuery.data ?? []).map((adjustment) => (
                  <tr key={adjustment.id}>
                    <td className="px-4 py-3">{adjustment.type === "EARNING" ? "Alacak" : "Kesinti"}</td>
                    <td className="px-4 py-3 font-medium">{formatMoney(adjustment.amount)}</td>
                    <td className="px-4 py-3">{formatPeriod(adjustment.adjustmentPeriod)}</td>
                    <td className="px-4 py-3 text-slate-600">{adjustment.reason}</td>
                    <td className="px-4 py-3">{adjustment.status === "APPROVED" ? "Onaylandı" : adjustment.status === "REJECTED" ? "Reddedildi" : "Bekliyor"}</td>
                    <td className="px-4 py-3">{adjustment.status === "PENDING" ? <div className="flex gap-2"><button type="button" onClick={() => approveAdjustment.mutate(adjustment.id)} disabled={approveAdjustment.isPending} className="rounded bg-emerald-50 px-2 py-1 text-xs text-emerald-700">Onayla</button><button type="button" onClick={() => rejectAdjustment.mutate(adjustment.id)} disabled={rejectAdjustment.isPending} className="rounded bg-red-50 px-2 py-1 text-xs text-red-700">Reddet</button></div> : "—"}</td>
                  </tr>
                ))}</tbody>
              </table></div>
            )}
            <form onSubmit={submitAdjustment} className="grid gap-3 border-t border-slate-100 pt-4 md:grid-cols-4">
              <label className="space-y-1 text-sm text-slate-600"><span>Düzeltme türü</span><select value={adjustmentType} onChange={(event) => setAdjustmentType(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5"><option value="EARNING">Ek ödeme / alacak</option><option value="DEDUCTION">Kesinti</option></select></label>
              <label className="space-y-1 text-sm text-slate-600"><span>Tutar (₺)</span><input required min="0.01" step="0.01" type="number" value={adjustmentAmount} onChange={(event) => setAdjustmentAmount(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
              <label className="space-y-1 text-sm text-slate-600 md:col-span-2"><span>Açıklama</span><input required maxLength={500} value={adjustmentReason} onChange={(event) => setAdjustmentReason(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label>
              <div className="md:col-span-4"><button type="submit" disabled={createAdjustment.isPending || !adjustmentAmount || !adjustmentReason.trim()} className="rounded-lg bg-slate-800 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50">Düzeltme kaydı oluştur</button>{createAdjustment.error ? <p role="alert" className="mt-2 text-sm text-red-700">{createAdjustment.error.response?.data?.message ?? "Düzeltme oluşturulamadı."}</p> : null}</div>
            </form>
          </div>
        ) : null}
      </section>
    </div>
  );
}
