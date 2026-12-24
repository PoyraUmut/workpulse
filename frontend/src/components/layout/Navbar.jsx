import { Bell } from "lucide-react";
import { useNavigate } from "react-router-dom";

import { ROUTES } from "../../lib/routes";
import { useUnreadNotificationCount } from "../../features/notification/hooks/useNotifications";
import { useAuthSession } from "../../features/auth/hooks/useAuthSession";

export default function Navbar() {
  const { endSession } = useAuthSession();
  const navigate = useNavigate();
  const unreadQuery = useUnreadNotificationCount();
  const unreadCount = unreadQuery.data ?? 0;

  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
      <h2 className="text-lg font-semibold text-slate-800">
        WorkPulse
      </h2>

      <div className="flex items-center gap-4">
        <button
          type="button"
          onClick={() => navigate(ROUTES.NOTIFICATIONS)}
          aria-label={unreadCount > 0 ? "Bildirimler, " + unreadCount + " okunmamış" : "Bildirimler"}
          className="relative rounded-lg p-2 text-slate-600 transition hover:bg-slate-100 hover:text-slate-900"
        >
          <Bell size={20} aria-hidden="true" />
          {unreadCount > 0 ? (
            <span className="absolute -right-1 -top-1 flex min-h-5 min-w-5 items-center justify-center rounded-full bg-red-600 px-1 text-[10px] font-bold text-white">
              {unreadCount > 99 ? "99+" : unreadCount}
            </span>
          ) : null}
        </button>

        <button
          type="button"
          className="text-sm font-medium text-blue-600 transition hover:text-blue-700"
          onClick={endSession}
        >
          Çıkış yap
        </button>
      </div>
    </header>
  );
}
