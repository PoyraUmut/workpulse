export default function DashboardMetricCard({ icon: Icon, label, value, detail }) {
  return (
    <article className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div>
          <p className="text-sm font-medium text-slate-500">
            {label}
          </p>

          <p className="mt-3 text-3xl font-semibold text-slate-900">
            {value}
          </p>
        </div>

        <div className="rounded-lg bg-blue-50 p-3 text-blue-600">
          <Icon size={22} aria-hidden="true" />
        </div>
      </div>

      <p className="mt-3 text-sm text-slate-500">
        {detail}
      </p>
    </article>
  );
}
