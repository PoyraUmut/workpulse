import { useEffect, useState } from "react";

import {
  useOrganizationSettings,
  useUpdateOrganizationSettings,
} from "../hooks/useOrganizationSettings";

const weekdays = [
  ["MONDAY", "Pazartesi"],
  ["TUESDAY", "Salı"],
  ["WEDNESDAY", "Çarşamba"],
  ["THURSDAY", "Perşembe"],
  ["FRIDAY", "Cuma"],
  ["SATURDAY", "Cumartesi"],
  ["SUNDAY", "Pazar"],
];

const initialForm = {
  workingHoursStart: "09:00",
  workingHoursEnd: "18:00",
  annualLeaveDays: 14,
  probationPeriodMonths: 2,
  carryOverLeave: false,
  maxCarryOverDays: 0,
  payrollDay: 1,
  automaticPayroll: false,
  companyLanguage: "tr",
  workingDays: ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
};

function toForm(settings) {
  return {
    ...settings,
    workingHoursStart: settings.workingHoursStart?.slice(0, 5) ?? "09:00",
    workingHoursEnd: settings.workingHoursEnd?.slice(0, 5) ?? "18:00",
    workingDays: settings.workingDays ?? initialForm.workingDays,
  };
}

export default function OrganizationSettingsPage() {
  const { data, error, isLoading, refetch } = useOrganizationSettings();
  const updateSettings = useUpdateOrganizationSettings();
  const [form, setForm] = useState(initialForm);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    if (data) {
      setForm(toForm(data));
    }
  }, [data]);

  const updateField = (event) => {
    const { name, value, type, checked } = event.target;
    setSaved(false);
    setForm((current) => ({
      ...current,
      [name]: type === "checkbox" ? checked : value,
    }));
  };

  const toggleWorkingDay = (day) => {
    setSaved(false);
    setForm((current) => ({
      ...current,
      workingDays: current.workingDays.includes(day)
        ? current.workingDays.filter((item) => item !== day)
        : [...current.workingDays, day],
    }));
  };

  const submit = async (event) => {
    event.preventDefault();
    setSaved(false);
    try {
      await updateSettings.mutateAsync({
        ...form,
        workingHoursStart: `${form.workingHoursStart}:00`,
        workingHoursEnd: `${form.workingHoursEnd}:00`,
        annualLeaveDays: Number(form.annualLeaveDays),
        probationPeriodMonths: Number(form.probationPeriodMonths),
        maxCarryOverDays: Number(form.maxCarryOverDays),
        payrollDay: Number(form.payrollDay),
      });
      setSaved(true);
    } catch {
      setSaved(false);
    }
  };

  if (isLoading) {
    return <div className="h-72 animate-pulse rounded-xl bg-slate-100" />;
  }

  if (error) {
    return (
      <section className="rounded-xl border border-red-200 bg-red-50 p-6" role="alert">
        <p className="text-sm text-red-700">
          {error.response?.data?.message ?? "Organizasyon ayarları yüklenemedi."}
        </p>
        <button type="button" onClick={() => refetch()} className="mt-3 text-sm font-semibold text-red-800 underline">
          Tekrar dene
        </button>
      </section>
    );
  }

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Organizasyon Ayarları</h1>
        <p className="mt-1 text-sm text-slate-500">
          Çalışma takvimini ve temel şirket tercihlerini yönetin.
        </p>
      </header>

      <form onSubmit={submit} className="space-y-6">
        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <div>
            <h2 className="text-lg font-semibold text-slate-800">Çalışma takvimi</h2>
            <p className="mt-1 text-sm text-slate-500">Standart ve uzaktan çalışanların beklenen çalışma günleri bu takvime göre hesaplanır.</p>
          </div>

          <fieldset>
            <legend className="mb-3 text-sm font-medium text-slate-700">Çalışma günleri</legend>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {weekdays.map(([value, label]) => (
                <label key={value} className="flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2.5 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={form.workingDays.includes(value)}
                    onChange={() => toggleWorkingDay(value)}
                    className="h-4 w-4 rounded border-slate-300 text-blue-600 focus:ring-blue-500"
                  />
                  {label}
                </label>
              ))}
            </div>
            {form.workingDays.length === 0 ? (
              <p className="mt-2 text-xs text-red-600">En az bir çalışma günü seçmelisiniz.</p>
            ) : null}
          </fieldset>

          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block text-sm font-medium text-slate-700">
              Gün başlangıcı
              <input
                type="time"
                name="workingHoursStart"
                value={form.workingHoursStart}
                onChange={updateField}
                required
                className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </label>
            <label className="block text-sm font-medium text-slate-700">
              Gün bitişi
              <input
                type="time"
                name="workingHoursEnd"
                value={form.workingHoursEnd}
                onChange={updateField}
                required
                className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </label>
          </div>
        </section>

        <section className="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
          <h2 className="text-lg font-semibold text-slate-800">Şirket ve izin tercihleri</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="text-sm font-medium text-slate-700">
              Yıllık izin günü
              <input type="number" min="0" name="annualLeaveDays" value={form.annualLeaveDays} onChange={updateField} required className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2" />
            </label>
            <label className="text-sm font-medium text-slate-700">
              Deneme süresi (ay)
              <input type="number" min="0" name="probationPeriodMonths" value={form.probationPeriodMonths} onChange={updateField} required className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2" />
            </label>
            <label className="text-sm font-medium text-slate-700">
              En fazla devreden izin günü
              <input type="number" min="0" name="maxCarryOverDays" value={form.maxCarryOverDays} onChange={updateField} required className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2" />
            </label>
            <label className="text-sm font-medium text-slate-700">
              Maaş ödeme günü
              <input type="number" min="1" max="31" name="payrollDay" value={form.payrollDay} onChange={updateField} required className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2" />
            </label>
            <label className="text-sm font-medium text-slate-700">
              Şirket dili
              <select name="companyLanguage" value={form.companyLanguage} onChange={updateField} className="mt-1.5 block w-full rounded-lg border border-slate-300 px-3 py-2">
                <option value="tr">Türkçe</option>
                <option value="en">English</option>
              </select>
            </label>
          </div>
          <label className="flex items-center gap-3 text-sm text-slate-700">
            <input type="checkbox" name="carryOverLeave" checked={form.carryOverLeave} onChange={updateField} className="h-4 w-4 rounded border-slate-300 text-blue-600" />
            Kullanılmayan izinlerin devredilmesine izin ver
          </label>
          <label className="flex items-center gap-3 text-sm text-slate-700">
            <input type="checkbox" name="automaticPayroll" checked={form.automaticPayroll} onChange={updateField} className="h-4 w-4 rounded border-slate-300 text-blue-600" />
            Otomatik bordro işlemlerini etkinleştir
          </label>
        </section>

        <div className="flex flex-wrap items-center justify-end gap-3">
          {saved ? <p className="text-sm font-medium text-green-700" role="status">Ayarlar kaydedildi.</p> : null}
          {updateSettings.isError ? (
            <p className="text-sm text-red-600" role="alert">
              {updateSettings.error.response?.data?.message ?? "Ayarlar kaydedilemedi."}
            </p>
          ) : null}
          <button
            type="submit"
            disabled={updateSettings.isPending || form.workingDays.length === 0 || form.workingHoursEnd <= form.workingHoursStart}
            className="rounded-lg bg-blue-600 px-5 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {updateSettings.isPending ? "Kaydediliyor..." : "Ayarları kaydet"}
          </button>
        </div>
      </form>
    </div>
  );
}
