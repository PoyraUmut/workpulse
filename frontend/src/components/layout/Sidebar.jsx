import { NavLink } from "react-router-dom";

import { ROUTES } from "../../lib/routes";

export default function Sidebar() {
  return (
    <aside className="flex h-screen w-64 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div className="border-b border-slate-200 p-6">
        <h1 className="text-2xl font-bold text-blue-600">
          WorkPulse
        </h1>
      </div>

      <nav className="flex-1 p-4">
        <NavLink
          to={ROUTES.DASHBOARD}
          className="block rounded-lg bg-blue-50 px-4 py-3 text-sm font-medium text-blue-700"
        >
          Dashboard
        </NavLink>
      </nav>
    </aside>
  );
}
