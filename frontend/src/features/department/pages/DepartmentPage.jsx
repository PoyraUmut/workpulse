import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import {
  useCreateDepartment,
  useDeactivateDepartment,
  useDepartments,
  useUpdateDepartment,
} from "../hooks/useDepartments";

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

function DepartmentForm({ department, onSubmit, isPending, onCancel }) {
  const [name, setName] = useState(department?.name ?? "");
  const [description, setDescription] = useState(department?.description ?? "");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const submit = (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");

    onSubmit(
      { name: name.trim(), description: description.trim() },
      {
        onSuccess: () => {
          setSuccess(department ? "Departman güncellendi." : "Departman oluşturuldu.");
          if (!department) {
            setName("");
            setDescription("");
          }
        },
        onError: (requestError) => {
          setError(
            requestError.response?.data?.message ??
              "İşlem tamamlanamadı. Bilgileri kontrol edip tekrar deneyin."
          );
        },
      }
    );
  };

  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div>
        <h2 className="font-semibold text-slate-800">
          {department ? "Departmanı düzenle" : "Yeni departman"}
        </h2>
        <p className="mt-1 text-sm text-slate-500">
          Departmanlar çalışan kayıtlarında birincil organizasyon birimi olarak kullanılır.
        </p>
      </div>

      {error ? <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">{error}</p> : null}
      {success ? <p className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">{success}</p> : null}

      <div className="grid gap-3 sm:grid-cols-2">
        <Input label="Departman adı" value={name} onChange={(event) => setName(event.target.value)} maxLength={100} required />
        <Input label="Açıklama" value={description} onChange={(event) => setDescription(event.target.value)} maxLength={255} />
      </div>

      <div className="flex flex-col gap-2 sm:flex-row">
        <Button type="submit" disabled={isPending}>
          {isPending ? "Kaydediliyor..." : department ? "Değişiklikleri kaydet" : "Departman oluştur"}
        </Button>
        {onCancel ? <Button type="button" onClick={onCancel} className="bg-slate-200 text-slate-700 hover:bg-slate-300">Vazgeç</Button> : null}
      </div>
    </form>
  );
}

export default function DepartmentPage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const canManage = role === "ADMIN" || role === "SUPER_ADMIN";
  const departmentsQuery = useDepartments();
  const createMutation = useCreateDepartment();
  const updateMutation = useUpdateDepartment();
  const deactivateMutation = useDeactivateDepartment();
  const [editingDepartment, setEditingDepartment] = useState(null);
  const departments = departmentsQuery.data?.content ?? [];
  const activeCount = departments.filter((department) => department.status === "ACTIVE").length;

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Departman Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">Şirket departmanlarını ve çalışanların bağlı olduğu organizasyon birimlerini yönetin.</p>
      </header>

      {canManage ? (
        editingDepartment ? (
          <DepartmentForm
            key={editingDepartment.id}
            department={editingDepartment}
            onSubmit={(department, callbacks) => updateMutation.mutate(
              { id: editingDepartment.id, department },
              { ...callbacks, onSuccess: (updated) => {
                callbacks.onSuccess(updated);
                setEditingDepartment(null);
              } }
            )}
            isPending={updateMutation.isPending}
            onCancel={() => setEditingDepartment(null)}
          />
        ) : (
          <DepartmentForm
            onSubmit={(department, callbacks) => createMutation.mutate(department, callbacks)}
            isPending={createMutation.isPending}
          />
        )
      ) : (
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm text-slate-600">
          Departmanları görüntüleyebilirsiniz. Düzenleme işlemleri için yönetici yetkisi gerekir.
        </div>
      )}

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">Departmanlar</h2>
          <span className="text-sm text-slate-500">{activeCount} aktif / {departments.length} toplam</span>
        </div>

        {departmentsQuery.isLoading ? (
          <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : departmentsQuery.error ? (
          <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
            {departmentsQuery.error.response?.data?.message ?? "Departmanlar yüklenemedi."}
          </div>
        ) : departments.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
            Henüz departman bulunmuyor.
          </div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[640px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3 font-semibold">Departman</th>
                  <th className="px-5 py-3 font-semibold">Açıklama</th>
                  <th className="px-5 py-3 font-semibold">Durum</th>
                  {canManage ? <th className="px-5 py-3 font-semibold">İşlem</th> : null}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {departments.map((department) => (
                  <tr key={department.id}>
                    <td className="px-5 py-4 font-medium text-slate-800">{department.name}</td>
                    <td className="px-5 py-4 text-slate-600">{department.description || "—"}</td>
                    <td className="px-5 py-4">
                      <span className={`rounded-full px-3 py-1 text-xs font-semibold ${department.status === "ACTIVE" ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-600"}`}>
                        {department.status === "ACTIVE" ? "Aktif" : "Pasif"}
                      </span>
                    </td>
                    {canManage ? (
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
                          <button
                            type="button"
                            onClick={() => setEditingDepartment(department)}
                            className="font-medium text-blue-700 hover:text-blue-900"
                          >
                            Düzenle
                          </button>
                          {department.status === "ACTIVE" ? (
                            <button
                              type="button"
                              disabled={deactivateMutation.isPending}
                              onClick={() => {
                                const confirmed = window.confirm(
                                  `${department.name} departmanını pasife almak istiyor musunuz? Geçmiş çalışan kayıtları korunacak.`
                                );
                                if (confirmed) deactivateMutation.mutate(department.id);
                              }}
                              className="font-medium text-red-700 hover:text-red-900 disabled:opacity-50"
                            >
                              Pasife al
                            </button>
                          ) : null}
                        </div>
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
