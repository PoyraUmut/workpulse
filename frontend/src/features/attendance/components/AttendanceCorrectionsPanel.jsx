import { useState } from "react";

import {
  useApproveAttendanceCorrection,
  useCreateAttendanceCorrection,
  useMyAttendanceCorrections,
  usePendingAttendanceCorrections,
  useRejectAttendanceCorrection,
} from "../hooks/useAttendanceCorrections";

function localDateTimeValue(value) {
  return value ? value.slice(0, 16) : "";
}

function formatDateTime(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

function statusLabel(status) {
  if (status === "APPROVED") return "Onaylandı";
  if (status === "REJECTED") return "Reddedildi";
  return "Bekliyor";
}

export default function AttendanceCorrectionsPanel({
  canSubmit,
  canReview,
  attendanceRecords,
}) {
  const [attendanceId, setAttendanceId] = useState("");
  const [requestedCheckIn, setRequestedCheckIn] = useState("");
  const [requestedCheckOut, setRequestedCheckOut] = useState("");
  const [reason, setReason] = useState("");
  const [message, setMessage] = useState("");
  const ownQuery = useMyAttendanceCorrections(canSubmit);
  const pendingQuery = usePendingAttendanceCorrections(canReview);
  const createMutation = useCreateAttendanceCorrection();
  const approveMutation = useApproveAttendanceCorrection();
  const rejectMutation = useRejectAttendanceCorrection();

  const completedRecords = attendanceRecords.filter((record) => record.checkOut && !record.breakStartedAt);
  const selectedRecord = completedRecords.find((record) => record.id === attendanceId);

  const selectAttendance = (id) => {
    setAttendanceId(id);
    const record = completedRecords.find((item) => item.id === id);
    setRequestedCheckIn(localDateTimeValue(record?.checkIn));
    setRequestedCheckOut(localDateTimeValue(record?.checkOut));
  };

  const submit = (event) => {
    event.preventDefault();
    setMessage("");
    createMutation.mutate(
      { attendanceId, requestedCheckIn, requestedCheckOut, reason },
      {
        onSuccess: () => {
          setMessage("Düzeltme talebiniz gönderildi.");
          setReason("");
        },
        onError: (error) => setMessage(error.response?.data?.message ?? "Talep gönderilemedi."),
      }
    );
  };

  const decide = (mutation, requestId) => {
    mutation.mutate(requestId, {
      onError: (error) => setMessage(error.response?.data?.message ?? "İşlem tamamlanamadı."),
    });
  };

  return (
    <div className="space-y-6">
      {canSubmit ? (
        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div>
            <h2 className="font-semibold text-slate-800">Puantaj düzeltme talebi</h2>
            <p className="mt-1 text-sm text-slate-500">Tamamlanmış bir kaydın giriş veya çıkış saatinde hata varsa yöneticinize talep gönderin.</p>
          </div>
          <form onSubmit={submit} className="space-y-4">
            <label className="block space-y-1 text-sm text-slate-600">
              <span>Puantaj kaydı</span>
              <select required value={attendanceId} onChange={(event) => selectAttendance(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
                <option value="">Kayıt seçin</option>
                {completedRecords.map((record) => (
                  <option key={record.id} value={record.id}>
                    {record.workDate} · {formatDateTime(record.checkIn)} – {formatDateTime(record.checkOut)}
                  </option>
                ))}
              </select>
            </label>
            {selectedRecord ? (
              <div className="grid gap-4 md:grid-cols-2">
                <label className="space-y-1 text-sm text-slate-600">
                  <span>Doğru giriş zamanı</span>
                  <input required type="datetime-local" value={requestedCheckIn} onChange={(event) => setRequestedCheckIn(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
                </label>
                <label className="space-y-1 text-sm text-slate-600">
                  <span>Doğru çıkış zamanı</span>
                  <input required type="datetime-local" value={requestedCheckOut} onChange={(event) => setRequestedCheckOut(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
                </label>
              </div>
            ) : null}
            <label className="block space-y-1 text-sm text-slate-600">
              <span>Düzeltme nedeni</span>
              <textarea required maxLength={500} rows={3} value={reason} onChange={(event) => setReason(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" placeholder="Örneğin: Kart okuyucu arızası nedeniyle giriş saati kaydedilmedi." />
            </label>
            {message ? <p role="status" className="text-sm text-slate-600">{message}</p> : null}
            <button type="submit" disabled={createMutation.isPending || !attendanceId} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50">
              {createMutation.isPending ? "Gönderiliyor..." : "Düzeltme talebi gönder"}
            </button>
          </form>
          <div className="space-y-2">
            <h3 className="text-sm font-semibold text-slate-700">Taleplerim</h3>
            {ownQuery.isLoading ? <p className="text-sm text-slate-500">Yükleniyor...</p> : (ownQuery.data?.content ?? []).length === 0 ? (
              <p className="text-sm text-slate-500">Henüz düzeltme talebiniz yok.</p>
            ) : (
              <div className="space-y-2">
                {(ownQuery.data?.content ?? []).map((request) => (
                  <div key={request.id} className="flex flex-wrap items-center justify-between gap-2 rounded-lg bg-slate-50 px-3 py-3 text-sm">
                    <span>{formatDateTime(request.requestedCheckIn)} – {formatDateTime(request.requestedCheckOut)}</span>
                    <span className="font-medium text-slate-700">{statusLabel(request.status)}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </section>
      ) : null}

      {canReview ? (
        <section className="space-y-3 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div>
            <h2 className="font-semibold text-slate-800">Bekleyen puantaj düzeltmeleri</h2>
            <p className="mt-1 text-sm text-slate-500">Yalnızca yetkiniz dahilindeki çalışanların talepleri listelenir.</p>
          </div>
          {pendingQuery.isLoading ? <p className="text-sm text-slate-500">Yükleniyor...</p> : (pendingQuery.data?.content ?? []).length === 0 ? (
            <p className="text-sm text-slate-500">Bekleyen düzeltme talebi yok.</p>
          ) : (
            <div className="space-y-3">
              {(pendingQuery.data?.content ?? []).map((request) => (
                <div key={request.id} className="space-y-2 rounded-lg border border-slate-200 p-4">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="font-medium text-slate-800">{request.employeeName}</p>
                    <span className="text-xs text-slate-500">{request.reason}</span>
                  </div>
                  <div className="grid gap-2 text-sm text-slate-600 md:grid-cols-2">
                    <p>Mevcut: {formatDateTime(request.currentCheckIn)} – {formatDateTime(request.currentCheckOut)}</p>
                    <p>Talep: {formatDateTime(request.requestedCheckIn)} – {formatDateTime(request.requestedCheckOut)}</p>
                  </div>
                  <div className="flex gap-2">
                    <button type="button" disabled={approveMutation.isPending || rejectMutation.isPending} onClick={() => decide(approveMutation, request.id)} className="rounded-md bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">Onayla</button>
                    <button type="button" disabled={approveMutation.isPending || rejectMutation.isPending} onClick={() => decide(rejectMutation, request.id)} className="rounded-md bg-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-300 disabled:opacity-50">Reddet</button>
                  </div>
                </div>
              ))}
            </div>
          )}
          {message ? <p role="status" className="text-sm text-slate-600">{message}</p> : null}
        </section>
      ) : null}
    </div>
  );
}