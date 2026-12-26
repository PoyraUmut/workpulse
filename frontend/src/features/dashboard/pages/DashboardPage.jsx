import { ArrowRight, Clock3, UserCheck, UserRoundX, UsersRound, ChevronLeft, ChevronRight } from "lucide-react";
import { useState } from "react";
import { useSelector } from "react-redux";
import { Link } from "react-router-dom";

import { ROUTES } from "../../../lib/routes";
import DashboardMetricCard from "../components/DashboardMetricCard";
import { useDashboard, useMonthlyWorkforcePlan } from "../hooks/useDashboard";
import { readRoleFromAccessToken } from "../../../lib/jwt";
import { useBranches } from "../../branch/hooks/useBranches";
import { useDepartments } from "../../department/hooks/useDepartments";
import { useEmployees } from "../../employee/hooks/useEmployees";

function formatActivityValue(value) {
  return value
    .toLowerCase()
    .split("_")
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(" ");
}

function formatActivityDate(date) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(date));
}

function DashboardLoadingState() {
  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {[0, 1, 2, 3].map((item) => (
        <div
          key={item}
          className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white"
        />
      ))}
    </div>
  );
}


function formatPlanDate(value) {
  return new Intl.DateTimeFormat("tr-TR", {
    weekday: "short",
    day: "2-digit",
    month: "short",
  }).format(new Date(`${value}T00:00:00`));
}

function MonthlyWorkforcePlan({ year, month, onMonthChange }) {
  const [branchId, setBranchId] = useState("");
  const [departmentId, setDepartmentId] = useState("");
  const [workMode, setWorkMode] = useState("");
  const [employeeId, setEmployeeId] = useState("");
  const { data: branchResponse } = useBranches();
  const { data: departmentResponse } = useDepartments();
  const { data: employeeResponse } = useEmployees();
  const branches = branchResponse?.content ?? branchResponse?.data?.content ?? branchResponse ?? [];
  const departments = departmentResponse?.content ?? departmentResponse?.data?.content ?? departmentResponse ?? [];
  const employees = employeeResponse?.content ?? employeeResponse?.data?.content ?? employeeResponse ?? [];
  const { data, error, isLoading, refetch } = useMonthlyWorkforcePlan(year, month, branchId || undefined, departmentId || undefined, workMode || undefined, employeeId || undefined);
  const monthLabel = new Intl.DateTimeFormat("tr-TR", {
    month: "long",
    year: "numeric",
  }).format(new Date(year, month - 1, 1));

  const changeMonth = (offset) => {
    const next = new Date(year, month - 1 + offset, 1);
    onMonthChange(`${next.getFullYear()}-${String(next.getMonth() + 1).padStart(2, "0")}`);
  };

  return (
    <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h2 className="text-lg font-semibold text-slate-800">Aylık iş gücü planı</h2>
          <p className="mt-1 text-sm text-slate-500">Ofis, uzaktan ve vardiyalı çalışanların planlanan ve gerçekleşen çalışma özeti.</p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button type="button" aria-label="Önceki ay" onClick={() => changeMonth(-1)} className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50">
            <ChevronLeft size={18} />
          </button>
          <span className="min-w-32 text-center text-sm font-semibold capitalize text-slate-700">{monthLabel}</span>
          <button type="button" aria-label="Sonraki ay" onClick={() => changeMonth(1)} className="rounded-lg border border-slate-200 p-2 text-slate-600 hover:bg-slate-50">
            <ChevronRight size={18} />
          </button>
          <input aria-label="Ay seç" type="month" value={`${year}-${String(month).padStart(2, "0")}`} onChange={(event) => event.target.value && onMonthChange(event.target.value)} className="w-36 rounded-lg border border-slate-200 px-2 py-2 text-sm text-slate-700" />
          <select aria-label="Şube filtresi" value={branchId} onChange={(event) => setBranchId(event.target.value)} className="rounded-lg border border-slate-200 px-2 py-2 text-sm text-slate-700">
            <option value="">Tüm şubeler</option>
            {Array.isArray(branches) ? branches.map((branch) => <option key={branch.id} value={branch.id}>{branch.name}</option>) : null}
          </select>
          <select aria-label="Departman filtresi" value={departmentId} onChange={(event) => setDepartmentId(event.target.value)} className="rounded-lg border border-slate-200 px-2 py-2 text-sm text-slate-700">
            <option value="">Tüm departmanlar</option>
            {Array.isArray(departments) ? departments.map((department) => <option key={department.id} value={department.id}>{department.name}</option>) : null}
          </select>
          <select aria-label="Çalışma modeli filtresi" value={workMode} onChange={(event) => setWorkMode(event.target.value)} className="rounded-lg border border-slate-200 px-2 py-2 text-sm text-slate-700">
            <option value="">Tüm çalışma modelleri</option>
            <option value="STANDARD">Ofis</option>
            <option value="SHIFT">Vardiyalı</option>
            <option value="FLEXIBLE">Esnek</option>
            <option value="REMOTE">Uzaktan</option>
          </select>
          <select aria-label="Çalışan filtresi" value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} className="max-w-48 rounded-lg border border-slate-200 px-2 py-2 text-sm text-slate-700">
            <option value="">Tüm çalışanlar</option>
            {Array.isArray(employees) ? employees.filter((employee) => employee.status === "ACTIVE").map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>) : null}
          </select>
        </div>
      </div>

      {isLoading ? (
        <div className="h-32 animate-pulse rounded-lg bg-slate-100" />
      ) : error ? (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700" role="alert">
          {error.response?.data?.message ?? "Aylık iş gücü planı yüklenemedi."}
          <button type="button" onClick={() => refetch()} className="ml-3 font-semibold underline">Tekrar dene</button>
        </div>
      ) : data ? (
        <>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
            {[
              ["Beklenen çalışan-gün", data.expectedEmployeeDays],
              ["Devam oranı", `%${Number(data.attendanceRate).toFixed(1)}`],
              ["Devamsız çalışan-gün", data.absentEmployeeDays],
              ["Planlanan saat", Number(data.plannedHours).toFixed(1)],
              ["Gerçekleşen saat", Number(data.actualHours).toFixed(1)],
            ].map(([label, value]) => (
              <div key={label} className="rounded-lg bg-slate-50 p-4">
                <p className="text-xs font-medium text-slate-500">{label}</p>
                <p className="mt-2 text-xl font-semibold tabular-nums text-slate-800">{value}</p>
              </div>
            ))}
          </div>
          <div className="overflow-x-auto rounded-lg border border-slate-200">
            <table className="w-full min-w-[760px] text-left text-sm">
              <thead className="bg-slate-50 text-xs text-slate-500">
                <tr>
                  <th className="px-4 py-3 font-semibold">Gün</th>
                  <th className="px-4 py-3 font-semibold">Beklenen</th>
                  <th className="px-4 py-3 font-semibold">Gelen</th>
                  <th className="px-4 py-3 font-semibold">Eksik</th>
                  <th className="px-4 py-3 font-semibold">İzinli</th>
                  <th className="px-4 py-3 font-semibold">Planlanan saat</th>
                  <th className="px-4 py-3 font-semibold">Gerçekleşen saat</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.days.map((day) => (
                  <tr key={day.date}>
                    <td className="whitespace-nowrap px-4 py-3 font-medium text-slate-700">{formatPlanDate(day.date)}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{day.expectedEmployees}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{day.presentEmployees}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{day.staffingGap}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{day.employeesOnLeave}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{Number(day.plannedHours).toFixed(1)}</td>
                    <td className="px-4 py-3 tabular-nums text-slate-600">{Number(day.actualHours).toFixed(1)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="text-xs text-slate-500">Çalışan-gün toplamları günlük planlı çalışan sayılarının ay boyunca toplanmasıdır. Esnek çalışma modelindeki çalışanlar sabit program tanımlanmadığı için beklenen devama dahil edilmez.</p>
        </>
      ) : null}
    </section>
  );
}

export default function DashboardPage() {
  const { data, error, isLoading, refetch } = useDashboard();
  const accessToken = useSelector((state) => state.auth.session?.accessToken ?? "");
  const isAdmin = readRoleFromAccessToken(accessToken) === "ADMIN";
  const [selectedMonth, setSelectedMonth] = useState(() => {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, "0")}`;
  });
  const [selectedYear, selectedMonthNumber] = selectedMonth.split("-").map(Number);

  if (isLoading) {
    return <DashboardLoadingState />;
  }

  if (error) {
    const message = error.response?.data?.message ?? "Dashboard data could not be loaded.";

    return (
      <section className="rounded-xl border border-red-200 bg-red-50 p-6">
        <h1 className="text-lg font-semibold text-red-900">
          Dashboard unavailable
        </h1>

        <p className="mt-2 text-sm text-red-700">
          {message}
        </p>

        <button
          type="button"
          className="mt-4 rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-red-700"
          onClick={() => refetch()}
        >
          Try again
        </button>
      </section>
    );
  }

  const metrics = [
    {
      label: "Active Employees",
      value: data.activeEmployees,
      detail: "Employees currently marked as active",
      icon: UsersRound,
    },
    {
      label: "Present Today",
      value: data.todayPresentEmployees,
      detail: "Active employees with a present attendance record",
      icon: UserCheck,
    },
    {
      label: "Pending Leave Requests",
      value: data.pendingLeaveRequests,
      detail: "Requests waiting for a decision",
      icon: Clock3,
    },
    {
      label: "Absent Today",
      value: data.todayAbsentEmployees,
      detail: "Active employees without a present record today",
      icon: UserRoundX,
    },
  ];

  return (
    <div className="space-y-6">
      <section>
        <h1 className="text-2xl font-semibold text-slate-800">
          Dashboard
        </h1>

        <p className="mt-1 text-slate-500">
          Your organization at a glance.
        </p>
      </section>

      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {metrics.map((metric) => (
          <DashboardMetricCard key={metric.label} {...metric} />
        ))}
      </section>

      {isAdmin ? <MonthlyWorkforcePlan year={selectedYear} month={selectedMonthNumber} onMonthChange={setSelectedMonth} /> : null}

      <section className="grid gap-6 xl:grid-cols-[minmax(0,2fr)_minmax(280px,1fr)]">
        <article className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-4">
            <div>
              <h2 className="text-lg font-semibold text-slate-800">
                Recent Activity
              </h2>

              <p className="mt-1 text-sm text-slate-500">
                Latest actions recorded for your organization.
              </p>
            </div>
          </div>

          {data.recentActivities.length === 0 ? (
            <p className="mt-6 rounded-lg bg-slate-50 px-4 py-6 text-center text-sm text-slate-500">
              No recent activity is available yet.
            </p>
          ) : (
            <ul className="mt-5 divide-y divide-slate-100">
              {data.recentActivities.map((activity, index) => (
                <li key={`${activity.module}-${activity.action}-${activity.createdAt}-${index}`} className="py-4 first:pt-0">
                  <div className="flex items-start justify-between gap-4">
                    <div>
                      <p className="font-medium text-slate-800">
                        {formatActivityValue(activity.module)} · {formatActivityValue(activity.action)}
                      </p>

                      <p className="mt-1 text-sm text-slate-500">
                        {formatActivityDate(activity.createdAt)}
                      </p>
                    </div>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </article>

        <aside className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-lg font-semibold text-slate-800">
            Quick Access
          </h2>

          <p className="mt-1 text-sm text-slate-500">
            Continue with common HR tasks.
          </p>

          <div className="mt-5 space-y-3">
            <Link
              to={ROUTES.EMPLOYEES}
              className="flex items-center justify-between rounded-lg border border-slate-200 px-4 py-3 text-sm font-medium text-slate-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
            >
              Manage employees
              <ArrowRight size={18} aria-hidden="true" />
            </Link>

            <Link
              to={ROUTES.LEAVES}
              className="flex items-center justify-between rounded-lg border border-slate-200 px-4 py-3 text-sm font-medium text-slate-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-700"
            >
              Manage leave requests
              <ArrowRight size={18} aria-hidden="true" />
            </Link>
          </div>
        </aside>
      </section>
    </div>
  );
}
