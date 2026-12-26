import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import { readRoleFromAccessToken } from "../../../lib/jwt";

import { useEmployees, useMyTeam } from "../../employee/hooks/useEmployees";
import {
  useCreateShiftAssignments,
  useCreateBulkShiftAssignments,
  useEmployeeShiftAssignments,
  useMyShiftAssignments,
  useShiftAssignments,
  useShiftCalendar,
  useMyShiftCalendar,
  useEmployeeShiftCalendar,
  useShiftTemplates,
  useUpdateShiftAssignment,
  useCancelShiftAssignment,
  useCreateShiftTemplate,
  useUpdateShiftTemplate,
  useDeactivateShiftTemplate,
  useShiftAssignmentHistory,
  useShiftReportSummary,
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

function formatDateTime(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

export default function ShiftPage() {
  const session = useSelector((state) => state.auth.session);
  const role = readRoleFromAccessToken(session?.accessToken ?? "");
  const isAdmin = role === "ADMIN";
  const isManager = role === "MANAGER";
  const [historyMode, setHistoryMode] = useState(false);
  const canAssign = isAdmin || isManager;

  const employeesQuery = useEmployees(isAdmin);
  const teamQuery = useMyTeam(isManager);
  const templatesQuery = useShiftTemplates();
  const allAssignmentsQuery = useShiftCalendar(calendarRange.startDate, calendarRange.endDate, isAdmin && !historyMode);
  const historyQuery = useShiftAssignmentHistory(isAdmin && historyMode);
  const shiftSummaryQuery = useShiftReportSummary(isAdmin);
  const ownAssignmentsQuery = useMyShiftCalendar(calendarRange.startDate, calendarRange.endDate, !canAssign);

  const [employeeId, setEmployeeId] = useState("");
  const [shiftId, setShiftId] = useState("");
  const [startAt, setStartAt] = useState("");
  const [endAt, setEndAt] = useState("");
  const [repeatMode, setRepeatMode] = useState("NONE");
  const [repeatDayOfMonth, setRepeatDayOfMonth] = useState("1");
  const [calendarMonth, setCalendarMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const calendarRange = useMemo(() => {
    const [year, month] = calendarMonth.split("-").map(Number);
    const firstDay = new Date(year, month - 1, 1);
    const offset = (firstDay.getDay() + 6) % 7;
    const startDate = new Date(year, month - 1, 1 - offset);
    const endDate = new Date(startDate);
    endDate.setDate(startDate.getDate() + 41);
    const toDateKey = (date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
    return { startDate: toDateKey(startDate), endDate: toDateKey(endDate) };
  }, [calendarMonth]);
  const [bulkAssignment, setBulkAssignment] = useState(false);
  const [bulkEmployeeIds, setBulkEmployeeIds] = useState([]);
  const [templateName, setTemplateName] = useState("");
  const [templateDescription, setTemplateDescription] = useState("");
  const [templateStartTime, setTemplateStartTime] = useState("09:00");
  const [templateEndTime, setTemplateEndTime] = useState("17:00");
  const [templateBreakMinutes, setTemplateBreakMinutes] = useState("60");
  const [editingTemplateId, setEditingTemplateId] = useState(null);
  const [repeatUntil, setRepeatUntil] = useState("");
  const [repeatDays, setRepeatDays] = useState([]);
  const createMutation = useCreateShiftAssignments();
  const bulkMutation = useCreateBulkShiftAssignments();
  const updateMutation = useUpdateShiftAssignment();
  const cancelMutation = useCancelShiftAssignment();
  const createTemplate = useCreateShiftTemplate();
  const updateTemplate = useUpdateShiftTemplate();
  const deactivateTemplate = useDeactivateShiftTemplate();

  const employeeOptions = isAdmin
    ? employeesQuery.data?.content ?? []
    : teamQuery.data?.content ?? [];
  const selectedEmployeeQuery = useEmployeeShiftCalendar(employeeId, calendarRange.startDate, calendarRange.endDate, isManager && Boolean(employeeId));
  const assignments = !canAssign
    ? ownAssignmentsQuery.data ?? []
    : isAdmin
      ? historyMode ? historyQuery.data?.content ?? [] : allAssignmentsQuery.data ?? []
      : selectedEmployeeQuery.data ?? [];

  const handleRepeatDay = (day) => {
    setRepeatDays((current) =>
      current.includes(day) ? current.filter((value) => value !== day) : [...current, day]
    );
  };

  const templates = templatesQuery.data?.content ?? [];
  const assignmentsByDate = useMemo(() => assignments.reduce((grouped, assignment) => {
    const key = assignment.startAt.slice(0, 10);
    grouped[key] = [...(grouped[key] ?? []), assignment];
    return grouped;
  }, {}), [assignments]);
  const calendarDays = useMemo(() => {
    const [year, month] = calendarMonth.split("-").map(Number);
    const firstDay = new Date(year, month - 1, 1);
    const offset = (firstDay.getDay() + 6) % 7;
    return Array.from({ length: 42 }, (_, index) => {
      const date = new Date(year, month - 1, 1 - offset + index);
      const key = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
      return { key, date, inMonth: date.getMonth() === month - 1 };
    });
  }, [calendarMonth]);

  const handleTemplateSubmit = (event) => {
    event.preventDefault();
    const template = {
      name: templateName.trim(),
      description: templateDescription.trim(),
      startTime: templateStartTime,
      endTime: templateEndTime,
      breakMinutes: Number(templateBreakMinutes),
    };
    const options = {
      onSuccess: () => {
        setTemplateName("");
        setTemplateDescription("");
        setTemplateStartTime("09:00");
        setTemplateEndTime("17:00");
        setTemplateBreakMinutes("60");
        setEditingTemplateId(null);
      },
    };
    if (editingTemplateId) {
      updateTemplate.mutate({ shiftId: editingTemplateId, template }, options);
    } else {
      createTemplate.mutate(template, options);
    }
  };

  const handleEditTemplate = (template) => {
    setEditingTemplateId(template.id);
    setTemplateName(template.name);
    setTemplateDescription(template.description ?? "");
    setTemplateStartTime(template.startTime.slice(0, 5));
    setTemplateEndTime(template.endTime.slice(0, 5));
    setTemplateBreakMinutes(String(template.breakMinutes));
  };

  const handleDeactivateTemplate = (template) => {
    if (!window.confirm(`"${template.name}" şablonunu pasifleştirmek istiyor musunuz?`)) return;
    deactivateTemplate.mutate(template.id);
  };

  const changeCalendarMonth = (offset) => {
    const date = new Date(`${calendarMonth}-01T00:00:00`);
    date.setMonth(date.getMonth() + offset);
    setCalendarMonth(`${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}`);
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    const selectedTemplate = templates.find((template) => template.id === shiftId);
    if (!selectedTemplate || !startAt) return;
    const startTime = selectedTemplate.startTime.slice(0, 5);
    const endTime = selectedTemplate.endTime.slice(0, 5);
    const startDateTime = `${startAt}T${startTime}`;
    const endDate = new Date(`${startAt}T00:00:00`);
    if (endTime <= startTime) endDate.setDate(endDate.getDate() + 1);
    const endDateKey = `${endDate.getFullYear()}-${String(endDate.getMonth() + 1).padStart(2, "0")}-${String(endDate.getDate()).padStart(2, "0")}`;
    const assignment = {
      shiftId,
      startAt: startDateTime,
      endAt: `${endDateKey}T${endTime}`,
      repeatDays: repeatMode === "WEEKLY" ? repeatDays : [],
      repeatUntil: repeatMode !== "NONE" ? repeatUntil : null,
      repeatDayOfMonth: repeatMode === "MONTHLY" ? Number(repeatDayOfMonth) : null,
    };
    const options = {
      onSuccess: () => {
        setEmployeeId("");
        setBulkEmployeeIds([]);
        setBulkAssignment(false);
        setStartAt("");
        setEndAt("");
        setRepeatUntil("");
        setRepeatDays([]);
        setRepeatMode("NONE");
      },
    };
    if (bulkAssignment) {
      if (!bulkEmployeeIds.length) return;
      bulkMutation.mutate({ ...assignment, employeeIds: bulkEmployeeIds }, options);
    } else {
      if (!employeeId) return;
      createMutation.mutate({ ...assignment, employeeId }, options);
    }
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
    || (isAdmin && (historyMode ? historyQuery.isLoading : allAssignmentsQuery.isLoading)) || (isManager && Boolean(employeeId) && selectedEmployeeQuery.isLoading);

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Vardiya Planlama</h1>
        <p className="mt-1 text-sm text-slate-500">
          Vardiyaları çalışanlara atayın ve çalışma takvimini takip edin. Gece vardiyaları ertesi güne uzanabilir.
        </p>
      </header>

      {isAdmin ? (
        <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
          {[
            ["Toplam atama", shiftSummaryQuery.data?.totalAssignments],
            ["Yaklaşan", shiftSummaryQuery.data?.upcomingAssignments],
            ["Devam eden", shiftSummaryQuery.data?.inProgressAssignments],
            ["Tamamlanan", shiftSummaryQuery.data?.completedAssignments],
          ].map(([label, value]) => (
            <div key={label} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <p className="text-sm text-slate-500">{label}</p>
              <p className="mt-1 text-2xl font-semibold text-slate-800">{shiftSummaryQuery.isLoading ? "—" : value ?? 0}</p>
            </div>
          ))}
        </section>
      ) : null}

      {canAssign ? (
        <>
        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <div>
            <h2 className="font-semibold text-slate-800">Vardiya şablonları</h2>
            <p className="mt-1 text-sm text-slate-500">Başlangıç, bitiş ve mola sürelerini tanımlayın. Atamalarda bu saatler otomatik kullanılır.</p>
          </div>
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
            {templates.map((template) => (
              <article key={template.id} className="rounded-lg border border-slate-200 p-4">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="font-semibold text-slate-800">{template.name}</h3>
                    <p className="mt-1 text-sm text-slate-500">{template.startTime.slice(0, 5)}–{template.endTime.slice(0, 5)} · {template.breakMinutes} dk mola</p>
                    {template.description ? <p className="mt-2 text-xs text-slate-500">{template.description}</p> : null}
                  </div>
                  <span className={template.active ? "rounded-full bg-emerald-50 px-2 py-1 text-xs text-emerald-700" : "rounded-full bg-slate-100 px-2 py-1 text-xs text-slate-500"}>{template.active ? "Aktif" : "Pasif"}</span>
                </div>
                {template.active ? (
                  <div className="mt-3 flex gap-2">
                    <button type="button" onClick={() => handleEditTemplate(template)} className="rounded-md bg-blue-50 px-3 py-1.5 text-xs font-semibold text-blue-700">Düzenle</button>
                    <button type="button" onClick={() => handleDeactivateTemplate(template)} disabled={deactivateTemplate.isPending} className="rounded-md bg-red-50 px-3 py-1.5 text-xs font-semibold text-red-700 disabled:opacity-50">Pasifleştir</button>
                  </div>
                ) : null}
              </article>
            ))}
          </div>
          <form onSubmit={handleTemplateSubmit} className="grid gap-3 border-t border-slate-100 pt-4 md:grid-cols-2 xl:grid-cols-5">
            <label className="space-y-1 text-sm text-slate-600"><span>Şablon adı</span><input required maxLength={100} value={templateName} onChange={(event) => setTemplateName(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Başlangıç</span><input required type="time" value={templateStartTime} onChange={(event) => setTemplateStartTime(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Bitiş</span><input required type="time" value={templateEndTime} onChange={(event) => setTemplateEndTime(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Mola (dakika)</span><input required min="0" max="1440" type="number" value={templateBreakMinutes} onChange={(event) => setTemplateBreakMinutes(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2" /></label>
            <label className="space-y-1 text-sm text-slate-600"><span>Açıklama</span><input maxLength={500} value={templateDescription} onChange={(event) => setTemplateDescription(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2" /></label>
            <div className="flex items-end gap-2 xl:col-span-5">
              <button type="submit" disabled={createTemplate.isPending || updateTemplate.isPending || !templateName.trim()} className="rounded-lg bg-slate-800 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{editingTemplateId ? "Şablonu güncelle" : "Şablon oluştur"}</button>
              {editingTemplateId ? <button type="button" onClick={() => { setEditingTemplateId(null); setTemplateName(""); setTemplateDescription(""); }} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Vazgeç</button> : null}
              {createTemplate.error || updateTemplate.error ? <p role="alert" className="text-sm text-red-700">{(createTemplate.error ?? updateTemplate.error).response?.data?.message ?? "Şablon kaydedilemedi."}</p> : null}
            </div>
          </form>
        </section>
        <form onSubmit={handleSubmit} className="space-y-5 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
          <h2 className="font-semibold text-slate-800">Yeni vardiya ataması</h2>
          <div className="grid gap-4 md:grid-cols-2">
            <div className="space-y-2 text-sm text-slate-600">
              <label className="flex items-center gap-2"><input type="checkbox" checked={bulkAssignment} onChange={(event) => { setBulkAssignment(event.target.checked); setEmployeeId(""); setBulkEmployeeIds([]); }} /> Birden fazla çalışana ata</label>
              {bulkAssignment ? (
                <label className="block space-y-1"><span>Çalışanlar (çoklu seçim)</span><select multiple required value={bulkEmployeeIds} onChange={(event) => setBulkEmployeeIds(Array.from(event.target.selectedOptions, (option) => option.value))} className="h-32 w-full rounded-lg border border-slate-300 px-3 py-2.5">
                  {employeeOptions.map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>)}
                </select></label>
              ) : (
                <label className="block space-y-1"><span>Çalışan</span><select required value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
                  <option value="">Çalışan seçin</option>
                  {employeeOptions.map((employee) => <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>)}
                </select></label>
              )}
            </div>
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
              <span>Vardiya tarihi</span>
              <input required type="date" value={startAt} onChange={(event) => setStartAt(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" />
              <span className="block text-xs text-slate-400">Saatler seçilen vardiya şablonundan alınır.</span>
            </label>
            <div className="rounded-lg bg-slate-50 p-3 text-sm text-slate-600">
              <span className="block text-xs text-slate-400">Planlanan çalışma</span>
              {templates.find((template) => template.id === shiftId) ? `${templates.find((template) => template.id === shiftId).startTime.slice(0, 5)}–${templates.find((template) => template.id === shiftId).endTime.slice(0, 5)}` : "Önce şablon seçin"}
            </div>
          </div>

          <div className="space-y-3">
            <p className="text-sm font-medium text-slate-700">Tekrarlama</p>
            <div className="flex flex-wrap gap-4 text-sm text-slate-600">
              <label className="flex items-center gap-2"><input type="radio" checked={repeatMode === "NONE"} onChange={() => setRepeatMode("NONE")} /> Tek seferlik</label>
              <label className="flex items-center gap-2"><input type="radio" checked={repeatMode === "WEEKLY"} onChange={() => setRepeatMode("WEEKLY")} /> Haftalık</label>
              <label className="flex items-center gap-2"><input type="radio" checked={repeatMode === "MONTHLY"} onChange={() => setRepeatMode("MONTHLY")} /> Aylık</label>
            </div>
            {repeatMode === "WEEKLY" ? <div className="flex flex-wrap gap-3">{weekdays.map(([value, label]) => (
              <label key={value} className="flex items-center gap-2 text-sm text-slate-600">
                <input type="checkbox" checked={repeatDays.includes(value)} onChange={() => handleRepeatDay(value)} />{label}
              </label>
            ))}</div> : null}
            {repeatMode === "MONTHLY" ? <label className="block max-w-xs space-y-1 text-sm text-slate-600"><span>Ayın hangi günü?</span><input required type="number" min="1" max="31" value={repeatDayOfMonth} onChange={(event) => setRepeatDayOfMonth(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label> : null}
            {repeatMode !== "NONE" ? <label className="block max-w-xs space-y-1 text-sm text-slate-600"><span>Tekrar bitiş tarihi (en fazla 90 gün)</span><input required type="date" value={repeatUntil} min={startAt} onChange={(event) => setRepeatUntil(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5" /></label> : null}
          </div>

          {createMutation.error || bulkMutation.error ? (
            <p role="alert" className="text-sm text-red-700">
              {(createMutation.error ?? bulkMutation.error).response?.data?.message ?? "Vardiya atanamadı."}
            </p>
          ) : null}
          <button type="submit" disabled={createMutation.isPending || bulkMutation.isPending || (!employeeId && (!bulkAssignment || !bulkEmployeeIds.length)) || !shiftId} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50">
            {createMutation.isPending || bulkMutation.isPending ? "Kaydediliyor..." : bulkAssignment ? "Seçilen çalışanlara ata" : "Vardiyayı ata"}
          </button>
        </form>
        </>
      ) : null}

      {isManager && !employeeId ? (
        <div className="rounded-xl border border-slate-200 bg-white p-5 text-sm text-slate-500">
          Ekibinizin vardiyalarını görmek için önce bir çalışan seçin.
        </div>
      ) : null}

      <section className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <h2 className="font-semibold text-slate-800">{canAssign ? "Vardiya takvimi" : "Vardiyalarım"}</h2>
          <div className="flex items-center gap-3">
            {isAdmin ? <button type="button" onClick={() => setHistoryMode((value) => !value)} className="rounded-md border border-slate-200 px-3 py-1.5 text-sm">{historyMode ? "Aktif vardiyalar" : "Geçmiş ve tüm kayıtlar"}</button> : null}
            <span className="text-sm text-slate-500">{assignments.length} kayıt</span>
          </div>
        </div>
        <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <button type="button" onClick={() => changeCalendarMonth(-1)} className="rounded-md border border-slate-200 px-3 py-1.5 text-sm">Önceki</button>
            <h3 className="font-semibold text-slate-800">{new Intl.DateTimeFormat("tr-TR", { month: "long", year: "numeric" }).format(new Date(`${calendarMonth}-01T00:00:00`))}</h3>
            <button type="button" onClick={() => changeCalendarMonth(1)} className="rounded-md border border-slate-200 px-3 py-1.5 text-sm">Sonraki</button>
          </div>
          <div className="grid grid-cols-7 gap-1 text-center text-xs font-semibold text-slate-500">{weekdays.map(([, label]) => <div key={label} className="py-2">{label.slice(0, 3)}</div>)}</div>
          <div className="grid grid-cols-7 gap-1">
            {calendarDays.map((day) => (
              <div key={day.key} className={`min-h-24 rounded-md border p-1.5 ${day.inMonth ? "border-slate-200 bg-white" : "border-slate-100 bg-slate-50 text-slate-300"}`}>
                <span className="text-xs font-medium">{day.date.getDate()}</span>
                <div className="mt-1 space-y-1">
                  {(assignmentsByDate[day.key] ?? []).slice(0, 2).map((assignment) => <div key={assignment.id} title={`${assignment.shiftName} · ${assignment.employeeName ?? ""}`} className="truncate rounded bg-blue-50 px-1 py-0.5 text-left text-[10px] text-blue-700">{canAssign ? `${assignment.employeeName?.split(" ")[0]} · ` : ""}{assignment.shiftName}</div>)}
                  {(assignmentsByDate[day.key] ?? []).length > 2 ? <p className="text-[10px] text-slate-500">+{assignmentsByDate[day.key].length - 2} vardiya</p> : null}
                </div>
              </div>
            ))}
          </div>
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
                  {isAdmin && historyMode ? <th className="px-5 py-3">Durum</th> : null}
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
                    {isAdmin && historyMode ? <td className="px-5 py-4">{assignment.active ? "Aktif" : "Geçmiş / iptal"}</td> : null}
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