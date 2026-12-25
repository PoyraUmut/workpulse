import { useEffect, useState } from "react";
import { useSelector } from "react-redux";

import {
  useCreateSupportTicket,
  useReplyToSupportTicket,
  useSupportTicketMessages,
  useSupportTickets,
  useUpdateSupportTicketStatus,
} from "../hooks/useSupportTickets";

const STATUS_LABELS = {
  OPEN: "Açık",
  IN_PROGRESS: "İşlemde",
  WAITING_FOR_CUSTOMER: "Yanıtınız bekleniyor",
  RESOLVED: "Çözüldü",
  CLOSED: "Kapalı",
};

const CATEGORY_LABELS = {
  GENERAL: "Genel",
  BILLING: "Faturalandırma",
  ACCOUNT: "Hesap",
  BUG: "Teknik sorun",
};

const PRIORITY_LABELS = {
  LOW: "Düşük",
  NORMAL: "Normal",
  HIGH: "Yüksek",
  URGENT: "Acil",
};

function getRole(token) {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(payload);
    return JSON.parse(decoded.padEnd(Math.ceil(decoded.length / 4) * 4, "=")).role ?? null;
  } catch {
    return null;
  }
}

function formatDate(value) {
  return value
    ? new Intl.DateTimeFormat("tr-TR", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value))
    : "—";
}

export default function SupportPage() {
  const accessToken = useSelector((state) => state.auth.session?.accessToken ?? "");
  const role = getRole(accessToken);
  const isPlatform = role === "SUPER_ADMIN";
  const isAdmin = role === "ADMIN";
  const ticketsQuery = useSupportTickets(isPlatform);
  const createTicket = useCreateSupportTicket();
  const updateStatus = useUpdateSupportTicketStatus();
  const [selectedId, setSelectedId] = useState("");
  const [subject, setSubject] = useState("");
  const [category, setCategory] = useState("GENERAL");
  const [priority, setPriority] = useState("NORMAL");
  const [initialMessage, setInitialMessage] = useState("");
  const [reply, setReply] = useState("");
  const tickets = ticketsQuery.data?.content ?? [];
  const selectedTicket = tickets.find((ticket) => ticket.id === selectedId) ?? null;
  const messagesQuery = useSupportTicketMessages(selectedId, isPlatform);
  const replyMutation = useReplyToSupportTicket(isPlatform);

  useEffect(() => {
    if (!selectedId && tickets.length > 0) setSelectedId(tickets[0].id);
    if (selectedId && tickets.length > 0 && !tickets.some((ticket) => ticket.id === selectedId)) {
      setSelectedId(tickets[0].id);
    }
  }, [tickets, selectedId]);

  function handleCreate(event) {
    event.preventDefault();
    createTicket.mutate(
      { subject, category, priority, message: initialMessage },
      {
        onSuccess: (ticket) => {
          setSubject("");
          setCategory("GENERAL");
          setPriority("NORMAL");
          setInitialMessage("");
          setSelectedId(ticket.id);
        },
      }
    );
  }

  function handleReply(event) {
    event.preventDefault();
    if (!reply.trim() || !selectedId) return;
    replyMutation.mutate(
      { ticketId: selectedId, message: reply.trim() },
      { onSuccess: () => setReply("") }
    );
  }

  if (!isAdmin && !isPlatform) {
    return <div className="rounded-xl border border-slate-200 bg-white p-8 text-sm text-slate-600">Destek taleplerine erişim yetkiniz bulunmuyor.</div>;
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">{isPlatform ? "Destek Masası" : "Destek Talepleri"}</h1>
        <p className="mt-1 text-sm text-slate-500">
          {isPlatform ? "Kurumların destek taleplerini inceleyin ve yanıtlayın." : "WorkPulse destek ekibine talep iletin ve yanıtları takip edin."}
        </p>
      </header>

      {isAdmin ? (
        <form onSubmit={handleCreate} className="grid gap-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm lg:grid-cols-2">
          <div className="lg:col-span-2">
            <h2 className="font-semibold text-slate-800">Yeni destek talebi</h2>
          </div>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Konu</span>
            <input value={subject} onChange={(event) => setSubject(event.target.value)} maxLength={150} required className="w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-800 outline-none focus:border-blue-500" />
          </label>
          <div className="grid grid-cols-2 gap-3">
            <label className="space-y-1 text-sm text-slate-600">
              <span>Kategori</span>
              <select value={category} onChange={(event) => setCategory(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-800">
                {Object.entries(CATEGORY_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            </label>
            <label className="space-y-1 text-sm text-slate-600">
              <span>Öncelik</span>
              <select value={priority} onChange={(event) => setPriority(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-800">
                {Object.entries(PRIORITY_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
            </label>
          </div>
          <label className="space-y-1 text-sm text-slate-600 lg:col-span-2">
            <span>Açıklama</span>
            <textarea value={initialMessage} onChange={(event) => setInitialMessage(event.target.value)} maxLength={4000} rows={3} required className="w-full rounded-lg border border-slate-300 px-3 py-2 text-slate-800 outline-none focus:border-blue-500" />
          </label>
          <div className="lg:col-span-2">
            <button type="submit" disabled={createTicket.isPending} className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50">
              {createTicket.isPending ? "Gönderiliyor..." : "Talep oluştur"}
            </button>
            {createTicket.error ? <p role="alert" className="mt-2 text-sm text-red-700">{createTicket.error.response?.data?.message ?? "Talep oluşturulamadı."}</p> : null}
          </div>
        </form>
      ) : null}

      <div className="grid gap-5 xl:grid-cols-[minmax(280px,0.8fr)_minmax(0,1.6fr)]">
        <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
          <div className="border-b border-slate-100 p-4">
            <h2 className="font-semibold text-slate-800">Talepler</h2>
          </div>
          {ticketsQuery.isLoading ? <div className="p-5 text-sm text-slate-500">Yükleniyor...</div> : null}
          {ticketsQuery.error ? <div role="alert" className="p-5 text-sm text-red-700">Talepler yüklenemedi.</div> : null}
          {!ticketsQuery.isLoading && !ticketsQuery.error && tickets.length === 0 ? <div className="p-6 text-sm text-slate-500">Henüz destek talebi yok.</div> : null}
          <ul className="divide-y divide-slate-100">
            {tickets.map((ticket) => (
              <li key={ticket.id}>
                <button type="button" onClick={() => setSelectedId(ticket.id)} className={"w-full p-4 text-left transition hover:bg-slate-50 " + (selectedId === ticket.id ? "bg-blue-50" : "")}>
                  <span className="block truncate text-sm font-semibold text-slate-800">{ticket.subject}</span>
                  <span className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                    <span>{STATUS_LABELS[ticket.status] ?? ticket.status}</span>
                    <span>·</span>
                    <span>{formatDate(ticket.updatedAt)}</span>
                  </span>
                  {isPlatform ? <span className="mt-1 block truncate text-xs text-slate-500">{ticket.organizationName}</span> : null}
                </button>
              </li>
            ))}
          </ul>
        </section>

        <section className="flex min-h-[420px] flex-col rounded-xl border border-slate-200 bg-white shadow-sm">
          {!selectedTicket ? (
            <div className="flex flex-1 items-center justify-center p-8 text-sm text-slate-500">Görüntülemek için bir destek talebi seçin.</div>
          ) : (
            <>
              <div className="border-b border-slate-100 p-5">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <h2 className="font-semibold text-slate-800">{selectedTicket.subject}</h2>
                    <p className="mt-1 text-xs text-slate-500">
                      {CATEGORY_LABELS[selectedTicket.category]} · {PRIORITY_LABELS[selectedTicket.priority]} · {STATUS_LABELS[selectedTicket.status]}
                    </p>
                    {isPlatform ? <p className="mt-1 text-xs text-slate-500">{selectedTicket.organizationName} · {selectedTicket.createdByEmail}</p> : null}
                  </div>
                  {isPlatform ? (
                    <select value={selectedTicket.status} onChange={(event) => updateStatus.mutate({ ticketId: selectedId, status: event.target.value })} disabled={updateStatus.isPending || selectedTicket.status === "CLOSED"} className="rounded-lg border border-slate-300 px-3 py-2 text-xs text-slate-700 disabled:opacity-50">
                      {Object.entries(STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                    </select>
                  ) : null}
                </div>
              </div>
              <div className="flex-1 space-y-3 overflow-y-auto p-5">
                {messagesQuery.isLoading ? <p className="text-sm text-slate-500">Mesajlar yükleniyor...</p> : null}
                {messagesQuery.error ? <p role="alert" className="text-sm text-red-700">Mesajlar yüklenemedi.</p> : null}
                {(messagesQuery.data ?? []).map((item) => (
                  <article key={item.id} className={"max-w-[90%] rounded-xl p-4 " + (item.senderRole === "SUPER_ADMIN" ? "ml-auto bg-blue-50" : "bg-slate-100")}>
                    <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
                      <span>{item.senderRole === "SUPER_ADMIN" ? "WorkPulse Destek" : item.senderEmail}</span>
                      <time>{formatDate(item.createdAt)}</time>
                    </div>
                    <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-700">{item.message}</p>
                  </article>
                ))}
              </div>
              {selectedTicket.status !== "CLOSED" && selectedTicket.status !== "RESOLVED" ? (
                <form onSubmit={handleReply} className="flex gap-2 border-t border-slate-100 p-4">
                  <textarea value={reply} onChange={(event) => setReply(event.target.value)} rows={2} maxLength={4000} required placeholder="Yanıtınızı yazın..." className="min-w-0 flex-1 resize-y rounded-lg border border-slate-300 px-3 py-2 text-sm text-slate-800 outline-none focus:border-blue-500" />
                  <button type="submit" disabled={replyMutation.isPending || !reply.trim()} className="self-end rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50">
                    Gönder
                  </button>
                </form>
              ) : (
                <p className="border-t border-slate-100 p-4 text-xs text-slate-500">Çözülen veya kapatılan taleplere yeni mesaj gönderilemez.</p>
              )}
              {replyMutation.error || updateStatus.error ? <p role="alert" className="px-4 pb-4 text-sm text-red-700">İşlem tamamlanamadı. Lütfen tekrar deneyin.</p> : null}
            </>
          )}
        </section>
      </div>
    </div>
  );
}
