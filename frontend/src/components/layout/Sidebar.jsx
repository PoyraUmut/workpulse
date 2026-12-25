import { Building2, CalendarDays, LayoutDashboard, MapPin, UsersRound, UserRoundCog, Clock3, CalendarClock, Wallet, Files, Bell, CreditCard, LifeBuoy } from "lucide-react";
import { useSelector } from "react-redux";
import { NavLink } from "react-router-dom";

import { ROUTES } from "../../lib/routes";

const adminNavigationItems = [
  { to: ROUTES.DASHBOARD, label: "Kontrol Paneli", icon: LayoutDashboard },
  { to: ROUTES.EMPLOYEES, label: "Çalışanlar", icon: UsersRound },
  { to: ROUTES.DEPARTMENTS, label: "Departmanlar", icon: Building2 },
  { to: ROUTES.BRANCHES, label: "Şubeler", icon: MapPin },
  { to: ROUTES.ATTENDANCE, label: "Puantaj ve Mesai", icon: Clock3 },
  { to: ROUTES.LEAVES, label: "İzin Yönetimi", icon: CalendarDays },
  { to: ROUTES.SHIFTS, label: "Vardiya Planlama", icon: CalendarClock },
  { to: ROUTES.DOCUMENTS, label: "Belgeler", icon: Files },
  { to: ROUTES.NOTIFICATIONS, label: "Bildirimler", icon: Bell },
  { to: ROUTES.PAYROLL, label: "Bordro Yönetimi", icon: Wallet },
  { to: ROUTES.SUBSCRIPTION, label: "Abonelik", icon: CreditCard },
  { to: ROUTES.SUPPORT, label: "Destek", icon: LifeBuoy },
];

const managerNavigationItems = [
  { to: ROUTES.DASHBOARD, label: "Kontrol Paneli", icon: LayoutDashboard },
  { to: ROUTES.MY_TEAM, label: "Ekibim", icon: UserRoundCog },
  { to: ROUTES.ATTENDANCE, label: "Puantaj ve Mesai", icon: Clock3 },
  { to: ROUTES.LEAVES, label: "İzin Yönetimi", icon: CalendarDays },
  { to: ROUTES.SHIFTS, label: "Vardiya Planlama", icon: CalendarClock },
  { to: ROUTES.DOCUMENTS, label: "Belgeler", icon: Files },
  { to: ROUTES.NOTIFICATIONS, label: "Bildirimler", icon: Bell },
  { to: ROUTES.PAYROLL, label: "Bordrom", icon: Wallet },
];

const employeeNavigationItems = [
  { to: ROUTES.DASHBOARD, label: "Kontrol Paneli", icon: LayoutDashboard },
  { to: ROUTES.ATTENDANCE, label: "Puantajım", icon: Clock3 },
  { to: ROUTES.LEAVES, label: "İzinlerim", icon: CalendarDays },
  { to: ROUTES.SHIFTS, label: "Vardiyalarım", icon: CalendarClock },
  { to: ROUTES.DOCUMENTS, label: "Belgelerim", icon: Files },
  { to: ROUTES.NOTIFICATIONS, label: "Bildirimler", icon: Bell },
  { to: ROUTES.PAYROLL, label: "Bordrom", icon: Wallet },
];

export default function Sidebar() {
  const accessToken = useSelector((state) => state.auth.session?.accessToken ?? "");
  let role = null;
  try {
    const payload = accessToken.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(payload);
    role = JSON.parse(decoded.padEnd(Math.ceil(decoded.length / 4) * 4, "=")).role ?? null;
  } catch {
    role = null;
  }

  const visibleItems = role === "SUPER_ADMIN"
    ? [
        { to: ROUTES.PLATFORM_PAYMENTS, label: "Ödeme İncelemeleri", icon: CreditCard },
        { to: ROUTES.SUPPORT, label: "Destek Masası", icon: LifeBuoy },
      ]
    : role === "ADMIN"
      ? adminNavigationItems
      : role === "MANAGER"
        ? managerNavigationItems
        : role === "EMPLOYEE"
          ? employeeNavigationItems
          : [];

  return (
    <aside className="flex h-screen w-64 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div className="border-b border-slate-200 p-6">
        <h1 className="text-2xl font-bold text-blue-600">WorkPulse</h1>
      </div>
      <nav aria-label="Ana gezinme" className="flex-1 space-y-1 p-4">
        {visibleItems.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-lg px-4 py-3 text-sm font-medium transition ${isActive
                ? "bg-blue-50 text-blue-700"
                : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"}`
            }
          >
            <Icon size={18} aria-hidden="true" />
            {label}
          </NavLink>
        ))}
      </nav>
    </aside>
  );
}
