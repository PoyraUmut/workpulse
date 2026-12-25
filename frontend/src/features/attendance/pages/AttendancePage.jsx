import { useMemo } from "react";
import { useSelector } from "react-redux";

import Button from "../../../components/ui/Button";
import AttendanceCorrectionsPanel from "../components/AttendanceCorrectionsPanel";
import {
  useCheckIn,
  useCheckOut,
  useStartBreak,
  useEndBreak,
  useApproveOvertime,
  useRejectOvertime,
  useRecoverAttendance,
  useOwnAttendance,
  useTeamAttendance,
} from "../hooks/useAttendance";

function readRoleFromToken(token) {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(payload);
    const normalized = decoded.padEnd(Math.ceil(decoded.length / 4) * 4, "=");
    return JSON.parse(normalized).role ?? null;
  } catch {
    return null;
  }
}

function formatDate(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", { dateStyle: "medium" }).format(
    new Date(`${value}T00:00:00`)
  );
}

function formatTime(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(value));
}

function AttendanceTable({ records, isLoading, error, title, canApproveOvertime = false, onApproveOvertime, onRejectOvertime, canRecover = false, onRecover }) {
  return (
    <section className="space-y-3">
      <div className="flex items-center justify-between">
        <h2 className="font-semibold text-slate-800">{title}</h2>
        <span className="text-sm text-slate-500">{records.length} kayıt</span>
      </div>
      {isLoading ? (
        <div className="h-36 animate-pulse rounded-xl border border-slate-200 bg-white" />
      ) : error ? (
        <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
          {error.response?.data?.message ?? "Puantaj kayıtları yüklenemedi."}
        </div>
      ) : records.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Henüz puantaj kaydı bulunmuyor.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="w-full min-w-[940px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3 font-semibold">Çalışan</th>
                <th className="px-5 py-3 font-semibold">Tarih</th>
                <th className="px-5 py-3 font-semibold">Giriş</th>
                <th className="px-5 py-3 font-semibold">Çıkış</th>
                <th className="px-5 py-3 font-semibold">Planlanan vardiya</th>
                <th className="px-5 py-3 font-semibold">Gecikme</th>
                <th className="px-5 py-3 font-semibold">Erken çıkış</th>
                <th className="px-5 py-3 font-semibold">Planlanan mola</th>
                <th className="px-5 py-3 font-semibold">Gerçek mola</th>
                <th className="px-5 py-3 font-semibold">Net çalışma</th>
                <th className="px-5 py-3 font-semibold">Hesaplanan fazla mesai</th>
                <th className="px-5 py-3 font-semibold">Durum</th>
                <th className="px-5 py-3 font-semibold">Fazla mesai onayı</th>
                {canRecover ? <th className="px-5 py-3 font-semibold">İşlem</th> : null}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {records.map((record) => (
                <tr key={record.id}>
                  <td className="px-5 py-4 font-medium text-slate-800">{record.employeeName}</td>
                  <td className="px-5 py-4 text-slate-600">{formatDate(record.workDate)}</td>
                  <td className="px-5 py-4 text-slate-600">{formatTime(record.checkIn)}</td>
                  <td className="px-5 py-4 text-slate-600">{formatTime(record.checkOut)}</td>
                  <td className="px-5 py-4 text-slate-600">{record.scheduledStartAt && record.scheduledEndAt ? `${formatTime(record.scheduledStartAt)}–${formatTime(record.scheduledEndAt)}` : "Atama yok"}</td>
                  <td className="px-5 py-4 text-slate-600">{record.lateMinutes ?? 0} dk</td>
                  <td className="px-5 py-4 text-slate-600">{record.earlyDepartureMinutes ?? 0} dk</td>
                  <td className="px-5 py-4 text-slate-600">{record.scheduledBreakMinutes == null ? "—" : `${record.scheduledBreakMinutes} dk`}</td>
                  <td className="px-5 py-4 text-slate-600">{record.actualBreakMinutes ?? 0} dk</td>
                  <td className="px-5 py-4 text-slate-600">{record.workingMinutes ?? 0} dk</td>
                  <td className="px-5 py-4 text-slate-600">{record.overtimeMinutes ?? 0} dk</td>
                  <td className="px-5 py-4">
                    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${record.checkOut ? "bg-emerald-50 text-emerald-700" : "bg-amber-50 text-amber-700"}`}>
                      {record.checkOut ? "Tamamlandı" : "Devam ediyor"}
                    </span>
                  </td>
                  <td className="px-5 py-4">
                    {record.overtimeApprovalStatus === "PENDING" && canApproveOvertime ? (
                      <div className="flex gap-2">
                        <button type="button" onClick={() => onApproveOvertime(record.id)} className="rounded-md bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700">Onayla</button>
                        <button type="button" onClick={() => onRejectOvertime(record.id)} className="rounded-md bg-slate-200 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-300">Reddet</button>
                      </div>
                    ) : (
                      <span className="text-xs text-slate-600">
                        {record.overtimeApprovalStatus === "APPROVED" ? "Onaylandı" : record.overtimeApprovalStatus === "REJECTED" ? "Reddedildi" : record.overtimeApprovalStatus === "PENDING" ? "Onay bekliyor" : "Gerek yok"}
                      </span>
                    )}
                  </td>
                  {canRecover ? (
                    <td className="px-5 py-4">
                      {!record.checkOut ? (
                        <button
                          type="button"
                          onClick={() => onRecover(record)}
                          className="rounded-md bg-amber-100 px-3 py-1.5 text-xs font-semibold text-amber-800 hover:bg-amber-200"
                        >
                          Kaydı tamamla
                        </button>
                      ) : <span className="text-xs text-slate-400">—</span>}
                    </td>
                  ) : null}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function AttendancePage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(
    () => readRoleFromToken(session?.accessToken ?? ""),
    [session?.accessToken]
  );
  const isEmployee = role === "EMPLOYEE";
  const isManager = role === "MANAGER";
  const canSelfRecord = isEmployee || isManager;
  const canViewTeam = role === "ADMIN" || isManager;

  const ownQuery = useOwnAttendance(canSelfRecord);
  const teamQuery = useTeamAttendance(canViewTeam);
  const checkIn = useCheckIn();
  const checkOut = useCheckOut();
  const startBreak = useStartBreak();
  const endBreak = useEndBreak();
  const approveOvertime = useApproveOvertime();
  const rejectOvertime = useRejectOvertime();
  const recoverAttendance = useRecoverAttendance();

  const ownRecords = ownQuery.data?.content ?? [];
  const teamRecords = teamQuery.data?.content ?? [];
  const openSession = ownRecords.find((record) => !record.checkOut);
  const hasOpenSession = Boolean(openSession);
  const isOnBreak = Boolean(openSession?.breakStartedAt);

  const runAction = (mutation, variables = undefined) => {
    mutation.mutate(variables, {
      onError: (error) => {
        window.alert(error.response?.data?.message ?? "İşlem tamamlanamadı.");
      },
    });
  };

  const handleRecoverAttendance = (record) => {
    const checkOutAt = window.prompt(
      "Gerçek çıkış tarih/saatini YYYY-AA-GGTHH:mm biçiminde girin."
    );
    if (!checkOutAt) return;

    let breakEndedAt = null;
    if (record.breakStartedAt) {
      breakEndedAt = window.prompt(
        "Açık molanın gerçek bitiş tarih/saatini YYYY-AA-GGTHH:mm biçiminde girin."
      );
      if (!breakEndedAt) return;
    }

    runAction(recoverAttendance, {
      attendanceId: record.id,
      recovery: { checkOutAt, breakEndedAt },
    });
  };

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Puantaj ve Mesai</h1>
        <p className="mt-1 text-sm text-slate-500">
          Giriş ve çıkış kayıtlarını takip edin. Çalışma saatleri sunucu zamanı üzerinden kaydedilir.
        </p>
      </header>

      {canSelfRecord ? (
        <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="font-semibold text-slate-800">Mesai durumum</h2>
              <p className="mt-1 text-sm text-slate-500">
                {ownQuery.isLoading
                  ? "Durum kontrol ediliyor..."
                  : isOnBreak
                    ? "Molanız devam ediyor. İşe döndüğünüzde mola bitir seçeneğini kullanın."
                    : hasOpenSession
                      ? "Mesai kaydınız açık. Mola başlatabilir veya işiniz bittiğinde çıkış yapabilirsiniz."
                      : "Açık mesai kaydınız yok. İşe başladığınızda giriş yapın."}
              </p>
            </div>
            <div className="flex flex-col gap-2 sm:flex-row">
              <Button
                type="button"
                disabled={ownQuery.isLoading || hasOpenSession || checkIn.isPending}
                onClick={() => runAction(checkIn)}
              >
                {checkIn.isPending ? "Kaydediliyor..." : "İşe giriş yap"}
              </Button>
              <Button
                type="button"
                disabled={ownQuery.isLoading || !hasOpenSession || isOnBreak || checkOut.isPending}
                onClick={() => runAction(checkOut)}
                className="bg-slate-700 hover:bg-slate-800"
              >
                {checkOut.isPending ? "Kaydediliyor..." : "İşten çıkış yap"}
              </Button>
              <Button
                type="button"
                disabled={ownQuery.isLoading || !hasOpenSession || isOnBreak || startBreak.isPending}
                onClick={() => runAction(startBreak)}
                className="bg-amber-600 hover:bg-amber-700"
              >
                {startBreak.isPending ? "Kaydediliyor..." : "Mola başlat"}
              </Button>
              <Button
                type="button"
                disabled={ownQuery.isLoading || !isOnBreak || endBreak.isPending}
                onClick={() => runAction(endBreak)}
                className="bg-emerald-700 hover:bg-emerald-800"
              >
                {endBreak.isPending ? "Kaydediliyor..." : "Molayı bitir"}
              </Button>
            </div>
          </div>
          {ownQuery.error ? (
            <p className="mt-3 text-sm text-red-700" role="alert">
              {ownQuery.error.response?.data?.message ?? "Kendi puantaj bilgileriniz alınamadı."}
            </p>
          ) : null}
        </section>
      ) : null}

      {canSelfRecord ? (
        <AttendanceTable
          title="Kendi puantaj geçmişim"
          records={ownRecords}
          isLoading={ownQuery.isLoading}
          error={ownQuery.error}
        />
      ) : null}

      {canViewTeam ? (
        <AttendanceTable
          title={isManager ? "Ekibimin puantaj kayıtları" : "Şirket puantaj kayıtları"}
          records={teamRecords}
          isLoading={teamQuery.isLoading}
          error={teamQuery.error}
          canApproveOvertime
          canRecover
          onRecover={handleRecoverAttendance}
          onApproveOvertime={(attendanceId) => runAction(approveOvertime, attendanceId)}
          onRejectOvertime={(attendanceId) => runAction(rejectOvertime, attendanceId)}
        />
      ) : null}

      <AttendanceCorrectionsPanel
        canSubmit={canSelfRecord}
        canReview={canViewTeam}
        attendanceRecords={ownRecords}
      />
    </div>
  );
}
