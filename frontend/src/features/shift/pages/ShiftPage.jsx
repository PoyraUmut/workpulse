import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import { useEmployees, useMyTeam } from "../../employee/hooks/useEmployees";
import {
  useCreateShiftAssignments,
  useEmployeeShiftAssignments,
  useMyShiftAssignments,
  useShiftAssignments,
  useShiftTemplates,
  useUpdateShiftAssignment,
  useCancelShiftAssignment,
} from "../hooks/useShiftAssignments";

const weekdays = [
  ["MONDAY", "Pazartesi"],
  ["TUESDAY", "Salı"],
  ["WEDNESDAY", "Çarşamba"],
  ["THURSDAY", "Perşembe"],
  ["FRIDAY", "Cuma"],
  ["SATURDAY", "Cumartesi"],
  ["SUNDAY", "Pazar"],
];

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

function formatDateTime(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

export default function ShiftPage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const isAdmin = role === "ADMIN";
  const isManager = role === "MANAGER";
  const canAssign = isAdmin || isManager;

  const employeesQuery = useEmployees(isAdmin);
  const teamQuery = useMyTeam(isManager);
  const templatesQuery = useShiftTemplates();
  const allAssignmentsQuery = useShiftAssignments(isAdmin);
  const ownAssignmentsQuery = useMyShiftAssignments(!canAssign);

  const [employeeId, setEmployeeId] = useState("");
  const [shiftId, setShiftId] = useState("");
  const [startAt, setStartAt] = useState("");
  const [endAt, setEndAt] = useState("");
  const [repeatUntil, setRepeatUntil] = useState("");
  const [repeatDays, setRepeatDays] = useState([]);
  const createMutation = useCreateShiftAssignments();
  const updateMutation = useUpdateShiftAssignment();
  const cancelMutation = useCancelShiftAssignment();

  const employeeOptions = isAdmin
    ? employeesQuery.data?.content ?? []
    : teamQuery.data?.content ?? [];
  const selectedEmployeeQuery = useEmployeeShiftAssignments(employeeId, canAssign && Boolean(employeeId));
  const assignments = !canAssign
    ? ownAssignmentsQuery.data?.content ?? []
    : isAdmin
      ? allAssignmentsQuery.data?.content ?? []
      : selectedEmployeeQuery.data?.content ?? [];

  const handleRepeatDay = (day) => {
    setRepeatDays((current) =>
      current.includes(day) ? current.filter((value) => value !== day) : [...current, day]
    );
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    createMutation.mutate(
      {
        employeeId,
        shiftId,
        startAt,
        endAt,
        repeatDays,
        repeatUntil: repeatDays.length ? repeatUntil : null,
      },
      {
        onSuccess: () => {
          setStartAt("");
          setEndAt("");
          setRepeatUntil("");
          setRepeatDays([]);
        },
      }
    );
  };

  const handleEditAssignment = (assignment) => {
    const startAt = window.prompt(
      "Yeni başlangıç tarih/saatini YYYY-AA-GGTHH:mm biçiminde girin.",
      assignment.startAt.slice(0, 16)
    );
    if (!startAt) return;
    const endAt = window.prompt(
      "Yeni bitiş tarih/saatini YYYY-AA-GGTHH:mm biçiminde girin.",
      assignment.endAt.slice(0, 16)
    );
    if (!endAt) return;

    updateMutation.mutate(
      {
        assignmentId: assignment.id,
        assignment: { shiftId: assignment.shiftId, startAt, endAt },
      },
      {
        onError: (error) => window.alert(error.response?.data?.message ?? "Vardiya güncellenemedi."),
      }
    );
  };

  const handleCancelAssignment = (assignment) => {
    if (!window.confirm("Bu gelecek vardiya atamasını iptal etmek istiyor musunuz?")) return;
    cancelMutation.mutate(assignment.id, {
      onError: (error) => window.alert(error.response?.data?.message ?? "Vardiya iptal edilemedi."),
    });
  };

  const loading = templatesQuery.isLoading || (!canAssign && ownAssignmentsQuery.isLoading)
    || (isAdmin && employeesQuery.isLoading) || (isManager && teamQuery.isLoading)
    || (isAdmin && allAssignmentsQuery.isLoading) || (isManager && selectedEmployeeQuery.isLoading);

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Vardiya Planlama</h1>
        <p className="mt-1 text-sm text-slate-500">
          Vardiyaları çalışanlara atayın ve çalışma takvimini takip edin. Gece vardiyaları ertesi güne uzanabilir.
        </p>
      </header>

      {canAssign ? (
        <form onSubmit={handleSubmit} className="space-y-5 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="font-semibold text-slate-800">Yeni vardiya ataması</h2>
          <div className="grid gap-4 md:grid-cols-2">
            <label className="space-y-1 text-sm text-slate-600">
              <span>Çalışan</span>
              <select required value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
                <option value="">Çalışan seçin</option>
                {employeeOptions.map((employee) => (
                  <option key={employee.id} value={employee.id}>
                    {employee.firstName} {employee.lastName}
                  </option>
                ))}
              </select>
            </label>
            <label className="space-y-1 text-sm text-slate-600">
              <span>Vardiya şablonu</span>
              <select required value={shiftId} onChange={(event) => setShiftId(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
                <option value="">Vardiya seçin</option>
                {(templatesQuery.data?.content ?? []).filter((shift) => shift.active).map((shift) => (
                  <option key={shift.id} value={shift.id}>
                    {shift.name} ({shift.startTime?.slice(0, 5)}–{shift.endTime?.slice(0, 5)})
                  </option>
                ))}
              </select>
            </label>
            <label className="space-y-1 text-sm text-slate-600">
              <span>Başlangıç</span>
              <input required type="datetime-local" value={startAt} onChange={(event) => setStartAt(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
            </label>
            <label className="space-y-1 text-sm text-slate-600">
              <span>Bitiş</span>
              <input required type="datetime-local" value={endAt} onChange={(event) => setEndAt(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
            </label>
          </div>

          <div className="space-y-3">
            <p className="text-sm font-medium text-slate-700">Tekrarlama (isteğe bağlı)</p>
            <div className="flex flex-wrap gap-3">
              {weekdays.map(([value, label]) => (
                <label key={value} className="flex items-center gap-2 text-sm text-slate-600">
                  <input type="checkbox" checked={repeatDays.includes(value)} onChange={() => handleRepeatDay(value)} />
                  {label}
                </label>
              ))}
            </div>
            {repeatDays.length > 0 ? (
              <label className="block max-w-xs space-y-1 text-sm text-slate-600">
                <span>Tekrar bitiş tarihi (en fazla 90 gün)</span>
                <input required type="date" value={repeatUntil} min={startAt.slice(0, 10)} onChange={(event) => setRepeatUntil(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
              </label>
            ) : null}
          </div>

          {createMutation.error ? (
            <p role="alert" className="text-sm text-red-700">
              {createMutation.error.response?.data?.message ?? "Vardiya atanamadı."}
            </p>
          ) : null}
          <button type="submit" disabled={createMutation.isPending || !employeeId || !shiftId} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50">
            {createMutation.isPending ? "Kaydediliyor..." : "Vardiyayı ata"}
          </button>
        </form>
      ) : null}

      {isManager && !employeeId ? (
        <div className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-500">
          Ekibinizin vardiyalarını görmek için önce bir çalışan seçin.
        </div>
      ) : null}

      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">{canAssign ? "Vardiya takvimi" : "Vardiyalarım"}</h2>
          <span className="text-sm text-slate-500">{assignments.length} kayıt</span>
        </div>
        {loading ? (
          <div className="h-36 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : (isManager && !employeeId) ? null : assignments.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
            Henüz vardiya ataması bulunmuyor.
          </div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[640px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  {canAssign ? <th className="px-5 py-3">Çalışan</th> : null}
                  <th className="px-5 py-3">Vardiya</th>
                  <th className="px-5 py-3">Başlangıç</th>
                  <th className="px-5 py-3">Bitiş</th>
                  <th className="px-5 py-3">Mola</th>
                  {canAssign ? <th className="px-5 py-3">İşlem</th> : null}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {assignments.map((assignment) => (
                  <tr key={assignment.id}>
                    {canAssign ? <td className="px-5 py-4 font-medium text-slate-800">{assignment.employeeName}</td> : null}
                    <td className="px-5 py-4 font-medium text-slate-800">{assignment.shiftName}</td>
                    <td className="px-5 py-4 text-slate-600">{formatDateTime(assignment.startAt)}</td>
                    <td className="px-5 py-4 text-slate-600">{formatDateTime(assignment.endAt)}</td>
                    <td className="px-5 py-4 text-slate-600">{assignment.breakMinutes} dk</td>
                    {canAssign ? (
                      <td className="px-5 py-4">
                        {new Date(assignment.startAt) > new Date() ? (
                          <div className="flex gap-2">
                            <button
                              type="button"
                              onClick={() => handleEditAssignment(assignment)}
                              disabled={updateMutation.isPending}
                              className="rounded-md bg-blue-50 px-3 py-1.5 text-xs font-semibold text-blue-700 hover:bg-blue-100 disabled:opacity-50"
                            >
                              Düzenle
                            </button>
                            <button
                              type="button"
                              onClick={() => handleCancelAssignment(assignment)}
                              disabled={cancelMutation.isPending}
                              className="rounded-md bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-100 disabled:opacity-50"
                            >
                              İptal et
                            </button>
                          </div>
                        ) : <span className="text-xs text-slate-400">Başlamış</span>}
                      </td>
                    ) : null}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}