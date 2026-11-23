import { ArrowRight, Clock3, UserCheck, UserRoundX, UsersRound } from "lucide-react";
import { Link } from "react-router-dom";

import { ROUTES } from "../../../lib/routes";
import DashboardMetricCard from "../components/DashboardMetricCard";
import { useDashboard } from "../hooks/useDashboard";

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

export default function DashboardPage() {
  const { data, error, isLoading, refetch } = useDashboard();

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
