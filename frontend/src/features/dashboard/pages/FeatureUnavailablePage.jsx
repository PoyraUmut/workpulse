import { Link } from "react-router-dom";

import { ROUTES } from "../../../lib/routes";

export default function FeatureUnavailablePage({ title }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
      <h1 className="text-2xl font-semibold text-slate-800">
        {title}
      </h1>

      <p className="mt-2 text-slate-500">
        This area is not available in the frontend yet.
      </p>

      <Link
        to={ROUTES.DASHBOARD}
        className="mt-5 inline-flex rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-blue-700"
      >
        Back to dashboard
      </Link>
    </section>
  );
}
