import { useState } from "react";

import {
  useDeleteNotification,
  useMarkNotificationAsRead,
  useNotifications,
} from "../hooks/useNotifications";

const TYPE_LABELS = {
  GENERAL: "Genel",
  SYSTEM: "Sistem",
  LEAVE: "İzin",
  ATTENDANCE: "Puantaj",
  PAYROLL: "Bordro",
  PERFORMANCE: "Performans",
  SUPPORT: "Destek",
  SHIFT: "Vardiya",
};

function formatDate(value) {
  return value
    ? new Intl.DateTimeFormat("tr-TR", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value))
    : "—";
}

export default function NotificationPage() {
  const query = useNotifications();
  const markRead = useMarkNotificationAsRead();
  const remove = useDeleteNotification();
  const [filter, setFilter] = useState("ALL");
  const notifications = query.data?.content ?? [];
  const visible = filter === "UNREAD"
    ? notifications.filter((notification) => !notification.isRead)
    : notifications;
  const unreadCount = notifications.filter((notification) => !notification.isRead).length;

  return (
    <div className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-slate-800">Bildirimler</h1>
          <p className="mt-1 text-sm text-slate-500">Hesabınıza gönderilen güncellemeler ve hatırlatmalar.</p>
        </div>
        <span className="rounded-full bg-blue-50 px-3 py-1.5 text-sm font-semibold text-blue-700">{unreadCount} okunmamış</span>
      </header>

      <div className="flex gap-2">
        <button type="button" onClick={() => setFilter("ALL")} className={"rounded-lg px-4 py-2 text-sm font-medium " + (filter === "ALL" ? "bg-blue-600 text-white" : "border border-slate-200 bg-white text-slate-600")}>Tümü</button>
        <button type="button" onClick={() => setFilter("UNREAD")} className={"rounded-lg px-4 py-2 text-sm font-medium " + (filter === "UNREAD" ? "bg-blue-600 text-white" : "border border-slate-200 bg-white text-slate-600")}>Okunmamış</button>
      </div>

      {query.isLoading ? (
        <div className="h-48 animate-pulse rounded-xl border border-slate-200 bg-white" />
      ) : query.error ? (
        <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">{query.error.response?.data?.message ?? "Bildirimler yüklenemedi."}</div>
      ) : visible.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-10 text-center">
          <h2 className="font-semibold text-slate-800">{filter === "UNREAD" ? "Okunmamış bildirim yok" : "Henüz bildiriminiz yok"}</h2>
          <p className="mt-2 text-sm text-slate-500">Yeni bildirimler burada görünecek.</p>
        </div>
      ) : (
        <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
          <ul className="divide-y divide-slate-100">
            {visible.map((notification) => (
              <li key={notification.id} className={"flex flex-col gap-3 p-5 sm:flex-row sm:items-start sm:justify-between " + (notification.isRead ? "" : "bg-blue-50/50")}>
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    {!notification.isRead ? <span className="h-2 w-2 rounded-full bg-blue-600" aria-label="Okunmamış" /> : null}
                    <h2 className="font-semibold text-slate-800">{notification.title}</h2>
                    <span className="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-600">{TYPE_LABELS[notification.type] ?? notification.type}</span>
                  </div>
                  <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-600">{notification.message}</p>
                  <p className="mt-2 text-xs text-slate-400">{formatDate(notification.createdAt)}</p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  {!notification.isRead ? (
                    <button type="button" onClick={() => markRead.mutate(notification.id)} disabled={markRead.isPending} className="rounded-lg border border-blue-200 px-3 py-2 text-xs font-semibold text-blue-700 hover:bg-blue-50 disabled:opacity-50">Okundu işaretle</button>
                  ) : null}
                  <button type="button" onClick={() => { if (window.confirm("Bu bildirim silinsin mi?")) remove.mutate(notification.id); }} disabled={remove.isPending} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 hover:bg-slate-50 disabled:opacity-50">Sil</button>
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}
      {markRead.error || remove.error ? <p role="alert" className="text-sm text-red-700">İşlem tamamlanamadı. Lütfen tekrar deneyin.</p> : null}
    </div>
  );
}
