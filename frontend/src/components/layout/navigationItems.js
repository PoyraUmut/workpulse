import { Building2, CalendarDays, LayoutDashboard, MapPin, UsersRound, UserRoundCog, Clock3, CalendarClock, Wallet, Files, Bell, CreditCard, LifeBuoy, Settings2 } from "lucide-react";
import { ROUTES } from "../../lib/routes.js";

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
  { to: ROUTES.SETTINGS, label: "Organizasyon Ayarları", icon: Settings2 },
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

const superAdminNavigationItems = [
  { to: ROUTES.PLATFORM_PAYMENTS, label: "Ödeme İncelemeleri", icon: CreditCard },
  { to: ROUTES.SUPPORT, label: "Destek Masası", icon: LifeBuoy },
];

export function getNavigationItems(role) {
  switch (role) {
    case "ADMIN":
      return adminNavigationItems;
    case "MANAGER":
      return managerNavigationItems;
    case "EMPLOYEE":
      return employeeNavigationItems;
    case "SUPER_ADMIN":
      return superAdminNavigationItems;
    default:
      return [];
  }
}
