import { useState } from "react";
import { useSelector } from "react-redux";

import { readRoleFromAccessToken } from "../../../lib/jwt";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import {
  useCreateEmployee,
  useDepartments,
  useBranches,
  useEmployees,
  useOffboardEmployee,
  useResendEmployeeInvitation,
  useRehireEmployee,
  useEmployeeEmploymentPeriods,
  useEmployeeAssignmentHistory,
  useUpdateEmployee,
} from "../hooks/useEmployees";

function localDateValue() {
  const now = new Date();
  return [now.getFullYear(), String(now.getMonth() + 1).padStart(2, "0"), String(now.getDate()).padStart(2, "0")].join("-");
}

function formatDate(value) {
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
  }).format(new Date(`${value}T00:00:00`));
}

function EmployeeStatus({ status }) {
  const labels = {
    ACTIVE: "Aktif",
    ON_LEAVE: "İzinde",
    INACTIVE: "Pasif",
  };
  const styles = {
    ACTIVE: "bg-emerald-50 text-emerald-700",
    ON_LEAVE: "bg-amber-50 text-amber-700",
    INACTIVE: "bg-slate-100 text-slate-600",
  };

  return (
    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${styles[status] ?? "bg-slate-100 text-slate-600"}`}>
      {labels[status] ?? status}
    </span>
  );
}

function EmployeeForm({ employee, rehire = false, departments = [], branches = [], employees = [], onSubmit, isPending, onCancel }) {
  const employmentPeriodsQuery = useEmployeeEmploymentPeriods(employee?.id, Boolean(employee));
  const assignmentHistoryQuery = useEmployeeAssignmentHistory(employee?.id, Boolean(employee));
  const [form, setForm] = useState({
    firstName: employee?.firstName ?? "",
    lastName: employee?.lastName ?? "",
    email: employee?.email ?? "",
    phone: employee?.phone ?? "",
    jobTitle: employee?.jobTitle ?? "",
    hireDate: rehire ? localDateValue() : employee?.hireDate ?? "",
    salary: employee?.salary?.toString() ?? "",
    departmentId: employee?.departmentId ?? "",
    branchId: employee?.branchId ?? "",
    managerId: employee?.managerId ?? "",
    isManager: Boolean(employee?.isManager),
    workMode: employee?.workMode ?? "SHIFT",
  });
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const update = (field) => (event) => {
    setForm((current) => ({ ...current, [field]: event.target.value }));
  };

  const submit = (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");

    const payload = rehire
      ? {
          hireDate: form.hireDate,
          salary: Number(form.salary),
          departmentId: form.departmentId,
          branchId: form.branchId,
          managerId: form.managerId || null,
          isManager: form.isManager,
        }
      : {
          firstName: form.firstName,
          lastName: form.lastName,
          email: form.email,
          phone: form.phone,
          jobTitle: form.jobTitle,
          hireDate: form.hireDate,
          salary: Number(form.salary),
          departmentId: form.departmentId,
          branchId: form.branchId,
          managerId: form.managerId || null,
          isManager: form.isManager,
          workMode: form.workMode,
        };

    onSubmit(payload, {
      onSuccess: () => {
        if (rehire) {
          setSuccess("İşe dönüş kaydedildi. Çalışanın hesabını yeniden etkinleştirmesi için davet gönderildi.");
          return;
        }
        if (employee) {
          setSuccess("Çalışan bilgileri güncellendi.");
          return;
        }
        setForm({
          firstName: "",
          lastName: "",
          email: "",
          phone: "",
          jobTitle: "",
          hireDate: "",
          salary: "",
          departmentId: "",
          branchId: "",
          managerId: "",
          isManager: false,
          workMode: "SHIFT",
        });
        setSuccess("Çalışan kaydedildi. Hesap aktivasyon daveti e-posta adresine gönderildi.");
      },
      onError: (requestError) => {
        setError(
          requestError.response?.data?.message ??
            "İşlem tamamlanamadı. Bilgileri kontrol edip tekrar deneyin."
        );
      },
    });
  };

  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div>
        <h2 className="font-semibold text-slate-800">{rehire ? "Çalışanı yeniden işe al" : employee ? "Çalışan bilgilerini düzenle" : "Yeni çalışan ekle"}</h2>
        <p className="mt-1 text-sm text-slate-500">
          {rehire ? "Yeni işe giriş tarihini, ücretini ve organizasyon atamalarını belirleyin. Çalışan yeni davet bağlantısıyla hesabını yeniden etkinleştirir." : employee ? "Çalışanın temel bilgilerini güncelleyin." : "Çalışan kaydedildiğinde hesap aktivasyon daveti gönderilir."}
        </p>
      </div>

      {error ? <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">{error}</p> : null}
      {success ? <p className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">{success}</p> : null}

      <div className="grid gap-3 sm:grid-cols-2">
        <Input label="Ad" value={form.firstName} onChange={update("firstName")} disabled={rehire} required />
        <Input label="Soyad" value={form.lastName} onChange={update("lastName")} disabled={rehire} required />
        <Input label="E-posta" type="email" value={form.email} onChange={update("email")} disabled={Boolean(employee)} required />
        <Input label="Telefon" type="tel" value={form.phone} onChange={update("phone")} disabled={rehire} required />
        {employee ? <p className="text-xs text-slate-500 sm:col-span-2">E-posta adresi hesap erişimiyle bağlantılı olduğu için bu ekrandan değiştirilemez.</p> : null}
        <Input label="Pozisyon" value={form.jobTitle} onChange={update("jobTitle")} disabled={rehire} required />
        {!rehire ? (
          <label className="block">
            <span className="mb-1.5 block text-sm font-medium text-slate-700">Çalışma modeli</span>
            <select value={form.workMode} onChange={update("workMode")} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-blue-600">
              <option value="STANDARD">Standart mesai (ofis)</option>
              <option value="SHIFT">Vardiyalı çalışma</option>
              <option value="FLEXIBLE">Esnek çalışma</option>
              <option value="REMOTE">Uzaktan çalışma</option>
            </select>
            <span className="mt-1 block text-xs text-slate-500">Esnek çalışanlar için henüz sabit mesai tanımlanmadığından otomatik devamsızlık üretilmez.</span>
          </label>
        ) : null}
        <Input label="İşe giriş tarihi" type="date" value={form.hireDate} onChange={update("hireDate")} disabled={Boolean(employee) && !rehire} required />
        <Input label="Aylık ücret (TL)" type="number" min="0.01" step="0.01" value={form.salary} onChange={update("salary")} required />
        <label className="block">
          <span className="mb-1.5 block text-sm font-medium text-slate-700">Birincil şube</span>
          <select value={form.branchId} onChange={update("branchId")} required className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-blue-600">
            <option value="">Şube seçin</option>
            {branches.map((branch) => <option key={branch.id} value={branch.id}>{branch.name}</option>)}
          </select>
        </label>

        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={form.isManager} onChange={(event) => setForm((current) => ({ ...current, isManager: event.target.checked, managerId: event.target.checked ? "" : current.managerId }))} />
          Bu çalışan ekip yöneticisi olacak
        </label>
        <label className="block">
          <span className="mb-1.5 block text-sm font-medium text-slate-700">Doğrudan yönetici</span>
          <select value={form.managerId} onChange={update("managerId")} className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-blue-600" disabled={form.isManager}>
            <option value="">Yönetici seçilmedi</option>
            {employees.filter((candidate) => candidate.isManager && candidate.id !== employee?.id && candidate.status === "ACTIVE").map((candidate) => <option key={candidate.id} value={candidate.id}>{candidate.firstName} {candidate.lastName}</option>)}
          </select>
        </label>
        <label className="block">
          <span className="mb-1.5 block text-sm font-medium text-slate-700">Departman</span>
          <select
            value={form.departmentId}
            onChange={update("departmentId")}
            required
            className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-blue-600"
          >
            <option value="">Departman seçin</option>
            {departments.map((department) => (
              <option key={department.id} value={department.id}>{department.name}</option>
            ))}
          </select>
        </label>
      </div>

      {employee ? (
        <section className="rounded-lg border border-slate-200 p-4">
          <h3 className="text-sm font-semibold text-slate-800">Şube, departman ve yönetici geçmişi</h3>
          {assignmentHistoryQuery.isLoading ? (
            <p className="mt-2 text-sm text-slate-500">Atama geçmişi yükleniyor...</p>
          ) : assignmentHistoryQuery.error ? (
            <p className="mt-2 text-sm text-red-700" role="alert">Atama geçmişi yüklenemedi.</p>
          ) : assignmentHistoryQuery.data?.length ? (
            <ol className="mt-3 space-y-3">
              {assignmentHistoryQuery.data.map((assignment) => (
                <li key={assignment.id} className="border-l-2 border-slate-200 pl-3">
                  <p className="text-sm font-medium text-slate-800">
                    {assignment.branchName} · {assignment.departmentName} · {assignment.managerName || "Yönetici atanmamış"}
                  </p>
                  <p className="mt-1 text-xs text-slate-500">
                    {formatDate(assignment.effectiveFrom)} – {assignment.current ? "Devam ediyor" : assignment.effectiveTo ? formatDate(assignment.effectiveTo) : "Bitiş tarihi bilinmiyor"}
                  </p>
                  {assignment.legacySnapshot ? <p className="mt-1 text-xs text-amber-700">Bu kayıt sistem geçişindeki mevcut atamayı gösterir; önceki atama değişikliklerinin tarihi mevcut değildir.</p> : null}
                </li>
              ))}
            </ol>
          ) : (
            <p className="mt-2 text-sm text-slate-500">Henüz atama geçmişi bulunmuyor.</p>
          )}
        </section>
      ) : null}

      {employee ? (
        <section className="rounded-lg border border-slate-200 p-4">
          <h3 className="text-sm font-semibold text-slate-800">İstihdam geçmişi</h3>
          {employmentPeriodsQuery.isLoading ? (
            <p className="mt-2 text-sm text-slate-500">Geçmiş yükleniyor...</p>
          ) : employmentPeriodsQuery.error ? (
            <p className="mt-2 text-sm text-red-700" role="alert">İstihdam geçmişi yüklenemedi.</p>
          ) : employmentPeriodsQuery.data?.length ? (
            <ol className="mt-3 space-y-3">
              {employmentPeriodsQuery.data.map((period) => (
                <li key={period.id} className="border-l-2 border-slate-200 pl-3">
                  <p className="text-sm font-medium text-slate-800">
                    {formatDate(period.startDate)} – {period.current ? "Devam ediyor" : period.endDate ? formatDate(period.endDate) + (period.endDateEstimated ? " (tahmini)" : "") : "Ayrılış tarihi eski kayıtlarda bulunmuyor"}
                  </p>
                  {period.terminationReason ? <p className="mt-1 text-xs text-slate-500">{period.terminationReason}</p> : null}
                </li>
              ))}
            </ol>
          ) : (
            <p className="mt-2 text-sm text-slate-500">Henüz istihdam geçmişi bulunmuyor.</p>
          )}
        </section>
      ) : null}

      <div className="flex flex-col gap-2 sm:flex-row">
        <Button type="submit" disabled={isPending}>
          {isPending ? "Kaydediliyor..." : employee ? "Değişiklikleri kaydet" : "Çalışanı kaydet"}
        </Button>
        {onCancel ? <Button type="button" onClick={onCancel} className="bg-slate-200 text-slate-700 hover:bg-slate-300">Vazgeç</Button> : null}
      </div>
    </form>
  );
}

function CreateEmployeeForm({ departments, branches, employees, onSubmit, isPending }) {
  return (
    <EmployeeForm
      departments={departments}
      branches={branches}
      employees={employees}
      onSubmit={onSubmit}
      isPending={isPending}
    />
  );
}

export default function EmployeePage() {
  const session = useSelector((state) => state.auth.session);
  const role = readRoleFromAccessToken(session?.accessToken ?? "");
  const canManage = role === "ADMIN" || role === "SUPER_ADMIN";
  const employeesQuery = useEmployees(canManage);
  const departmentsQuery = useDepartments(canManage);
  const branchesQuery = useBranches(canManage);
  const createMutation = useCreateEmployee();
  const updateMutation = useUpdateEmployee();
  const offboardMutation = useOffboardEmployee();
  const resendInvitationMutation = useResendEmployeeInvitation();
  const rehireMutation = useRehireEmployee();
  const [editingEmployee, setEditingEmployee] = useState(null);
  const [rehiringEmployee, setRehiringEmployee] = useState(null);
  const employees = employeesQuery.data?.content ?? [];
  const departments = (departmentsQuery.data?.content ?? []).filter(
    (department) => department.status === "ACTIVE"
  );
  const branches = (branchesQuery.data?.content ?? []).filter(
    (branch) => branch.status === "ACTIVE"
  );

  if (!canManage) {
    return (
      <section className="rounded-xl border border-amber-200 bg-amber-50 p-6">
        <h1 className="font-semibold text-amber-900">Bu sayfaya erişim yetkiniz yok</h1>
        <p className="mt-2 text-sm text-amber-800">Çalışan kayıtlarına yalnızca yetkili İK kullanıcıları erişebilir.</p>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Çalışan Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">Şirket çalışanlarını görüntüleyin, ekleyin ve bilgilerini güncelleyin.</p>
      </header>

      {rehiringEmployee ? (
        <EmployeeForm
          key={rehiringEmployee.id + "-rehire"}
          employee={rehiringEmployee}
          rehire
          departments={departments}
          branches={branches}
          employees={employees}
          onSubmit={(rehire, callbacks) => rehireMutation.mutate(
            { id: rehiringEmployee.id, rehire },
            callbacks
          )}
          isPending={rehireMutation.isPending}
          onCancel={() => setRehiringEmployee(null)}
        />
      ) : editingEmployee ? (
        <EmployeeForm
          key={editingEmployee.id}
          employee={editingEmployee}
          departments={departments}
          branches={branches}
          employees={employees}
          onSubmit={(employee, callbacks) => updateMutation.mutate(
            { id: editingEmployee.id, employee },
            { ...callbacks, onSuccess: (updated) => {
              callbacks.onSuccess();
              setEditingEmployee(updated);
            } }
          )}
          isPending={updateMutation.isPending}
          onCancel={() => setEditingEmployee(null)}
        />
      ) : departmentsQuery.isLoading || branchesQuery.isLoading ? (
        <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />
      ) : departmentsQuery.error || branchesQuery.error ? (
        <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
          Departmanlar yüklenemedi. Çalışan eklemek için departman bilgisi gereklidir.
        </div>
      ) : departments.length === 0 || branches.length === 0 ? (
        <div className="rounded-xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-800">
          Henüz departman bulunmuyor. Çalışan eklemeden önce en az bir departman oluşturulmalı.
        </div>
      ) : (
        <CreateEmployeeForm
          departments={departments}
          branches={branches}
          employees={employees}
          onSubmit={(employee, callbacks) => createMutation.mutate(employee, callbacks)}
          isPending={createMutation.isPending}
        />
      )}

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">Çalışan listesi</h2>
          <span className="text-sm text-slate-500">{employees.length} çalışan</span>
        </div>

        {employeesQuery.isLoading ? (
          <div className="h-48 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : employeesQuery.error ? (
          <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
            {employeesQuery.error.response?.data?.message ?? "Çalışanlar yüklenemedi."}
          </div>
        ) : employees.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
            Henüz çalışan kaydı bulunmuyor.
          </div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[980px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3 font-semibold">Çalışan</th>
                  <th className="px-5 py-3 font-semibold">Pozisyon</th>
                  <th className="px-5 py-3 font-semibold">Çalışma modeli</th>
                  <th className="px-5 py-3 font-semibold">Şube</th>
                  <th className="px-5 py-3 font-semibold">E-posta</th>
                  <th className="px-5 py-3 font-semibold">İşe giriş</th>
                  <th className="px-5 py-3 font-semibold">Durum</th>
                  <th className="px-5 py-3 font-semibold">İşlem</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {employees.map((employee) => (
                  <tr key={employee.id}>
                    <td className="px-5 py-4 font-medium text-slate-800">{employee.firstName} {employee.lastName}</td>
                    <td className="px-5 py-4 text-slate-600">{employee.jobTitle}</td>
                    <td className="px-5 py-4 text-slate-600">{{ STANDARD: "Ofis", SHIFT: "Vardiyalı", FLEXIBLE: "Esnek", REMOTE: "Uzaktan" }[employee.workMode] ?? "Vardiyalı"}</td>
                    <td className="px-5 py-4 text-slate-600">{branchesQuery.data?.content?.find((branch) => branch.id === employee.branchId)?.name ?? "—"}</td>
                    <td className="px-5 py-4 text-slate-600">{employee.email}</td>
                    <td className="px-5 py-4 text-slate-600">{formatDate(employee.hireDate)}</td>
                    <td className="px-5 py-4"><EmployeeStatus status={employee.status} /></td>
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-3">
                        {employee.status !== "INACTIVE" ? (
                          <button
                            type="button"
                            onClick={() => { setRehiringEmployee(null); setEditingEmployee(employee); }}
                            className="font-medium text-blue-700 hover:text-blue-900"
                          >
                            Düzenle
                          </button>
                        ) : null}
                        {employee.status === "INACTIVE" ? (
                          <button
                            type="button"
                            onClick={() => { setEditingEmployee(null); setRehiringEmployee(employee); }}
                            className="font-medium text-emerald-700 hover:text-emerald-900"
                          >
                            İşe geri al
                          </button>
                        ) : (
                          <>
                            <button
                              type="button"
                              disabled={resendInvitationMutation.isPending}
                              onClick={() => {
                                const confirmed = window.confirm("Bu çalışana yeni bir hesap aktivasyon bağlantısı göndermek istiyor musunuz?");
                                if (confirmed) resendInvitationMutation.mutate(employee.id, {
                                  onSuccess: () => window.alert("Yeni aktivasyon bağlantısı gönderildi."),
                                  onError: (error) => window.alert(error.response?.data?.message ?? "Davet gönderilemedi."),
                                });
                              }}
                              className="font-medium text-indigo-700 hover:text-indigo-900 disabled:opacity-50"
                            >
                              Daveti yenile
                            </button>
                            <button
                              type="button"
                              disabled={offboardMutation.isPending}
                              onClick={() => {
                                const confirmed = window.confirm(
                                  `${employee.firstName} ${employee.lastName} adlı çalışanı işten ayrılmış olarak işaretlemek istiyor musunuz? Hesap erişimi kapatılacak.`
                                );
                                if (confirmed) {
                                  const reason = window.prompt("Ayrılış nedeni (isteğe bağlı):");
                                  if (reason !== null) {
                                    const now = new Date();
                                    const endDate = [
                                      now.getFullYear(),
                                      String(now.getMonth() + 1).padStart(2, "0"),
                                      String(now.getDate()).padStart(2, "0"),
                                    ].join("-");
                                    offboardMutation.mutate({
                                      id: employee.id,
                                      request: { endDate, reason: reason.trim() || null },
                                    });
                                  }
                                }
                              }}
                              className="font-medium text-red-700 hover:text-red-900 disabled:opacity-50"
                            >
                              İşten ayrıldı
                            </button>
                          </>
                        )}
                      </div>
                    </td>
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
