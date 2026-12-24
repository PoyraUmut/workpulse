import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import {
  useBranches,
  useActivateBranch,
  useCreateBranch,
  useDeactivateBranch,
  useUpdateBranch,
} from "../hooks/useBranches";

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

function BranchForm({ branch, onSubmit, isPending, onCancel }) {
  const [form, setForm] = useState({
    name: branch?.name ?? "",
    address: branch?.address ?? "",
    phone: branch?.phone ?? "",
  });
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const update = (field) => (event) => setForm((current) => ({ ...current, [field]: event.target.value }));

  const submit = (event) => {
    event.preventDefault();
    setError("");
    setSuccess("");
    onSubmit(
      { name: form.name.trim(), address: form.address.trim(), phone: form.phone.trim() },
      {
        onSuccess: () => {
          setSuccess(branch ? "Şube güncellendi." : "Şube oluşturuldu.");
          if (!branch) setForm({ name: "", address: "", phone: "" });
        },
        onError: (requestError) => setError(
          requestError.response?.data?.message ?? "İşlem tamamlanamadı."
        ),
      }
    );
  };

  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div>
        <h2 className="font-semibold text-slate-800">{branch ? "Şubeyi düzenle" : "Yeni şube"}</h2>
        <p className="mt-1 text-sm text-slate-500">Şirketin fiziksel veya operasyonel çalışma lokasyonunu tanımlayın.</p>
      </div>
      {error ? <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">{error}</p> : null}
      {success ? <p className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700" role="status">{success}</p> : null}
      <div className="grid gap-3 sm:grid-cols-3">
        <Input label="Şube adı" value={form.name} onChange={update("name")} maxLength={100} required />
        <Input label="Adres" value={form.address} onChange={update("address")} maxLength={255} />
        <Input label="Telefon" type="tel" value={form.phone} onChange={update("phone")} maxLength={20} />
      </div>
      <div className="flex flex-col gap-2 sm:flex-row">
        <Button type="submit" disabled={isPending}>{isPending ? "Kaydediliyor..." : branch ? "Değişiklikleri kaydet" : "Şube oluştur"}</Button>
        {onCancel ? <Button type="button" onClick={onCancel} className="bg-slate-200 text-slate-700 hover:bg-slate-300">Vazgeç</Button> : null}
      </div>
    </form>
  );
}

export default function BranchPage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const canManage = role === "ADMIN" || role === "SUPER_ADMIN";
  const query = useBranches();
  const createMutation = useCreateBranch();
  const updateMutation = useUpdateBranch();
  const deactivateMutation = useDeactivateBranch();
  const activateMutation = useActivateBranch();
  const [editingBranch, setEditingBranch] = useState(null);
  const branches = query.data?.content ?? [];
  const activeCount = branches.filter((branch) => branch.status === "ACTIVE").length;

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Şube Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">Şirket şubelerini, adreslerini ve durumlarını yönetin.</p>
      </header>

      {canManage ? (
        editingBranch ? (
          <BranchForm
            key={editingBranch.id}
            branch={editingBranch}
            onSubmit={(branch, callbacks) => updateMutation.mutate(
              { id: editingBranch.id, branch },
              { ...callbacks, onSuccess: (updated) => {
                callbacks.onSuccess(updated);
                setEditingBranch(null);
              } }
            )}
            isPending={updateMutation.isPending}
            onCancel={() => setEditingBranch(null)}
          />
        ) : (
          <BranchForm onSubmit={(branch, callbacks) => createMutation.mutate(branch, callbacks)} isPending={createMutation.isPending} />
        )
      ) : (
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm text-slate-600">
          Şubeleri görüntüleyebilirsiniz. Düzenleme işlemleri için yönetici yetkisi gerekir.
        </div>
      )}

      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">Şubeler</h2>
          <span className="text-sm text-slate-500">{activeCount} aktif / {branches.length} toplam</span>
        </div>
        {query.isLoading ? (
          <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : query.error ? (
          <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
            {query.error.response?.data?.message ?? "Şubeler yüklenemedi."}
          </div>
        ) : branches.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Henüz şube bulunmuyor.</div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[720px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-5 py-3 font-semibold">Şube</th>
                  <th className="px-5 py-3 font-semibold">Adres</th>
                  <th className="px-5 py-3 font-semibold">Telefon</th>
                  <th className="px-5 py-3 font-semibold">Durum</th>
                  {canManage ? <th className="px-5 py-3 font-semibold">İşlem</th> : null}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {branches.map((branch) => (
                  <tr key={branch.id}>
                    <td className="px-5 py-4 font-medium text-slate-800">{branch.name}</td>
                    <td className="px-5 py-4 text-slate-600">{branch.address || "—"}</td>
                    <td className="px-5 py-4 text-slate-600">{branch.phone || "—"}</td>
                    <td className="px-5 py-4">
                      <span className={`rounded-full px-3 py-1 text-xs font-semibold ${branch.status === "ACTIVE" ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-600"}`}>
                        {branch.status === "ACTIVE" ? "Aktif" : "Pasif"}
                      </span>
                    </td>
                    {canManage ? (
                      <td className="px-5 py-4">
                        <div className="flex items-center gap-3">
                          <button type="button" onClick={() => setEditingBranch(branch)} className="font-medium text-blue-700 hover:text-blue-900">Düzenle</button>
                          {branch.status === "PASSIVE" ? (
                            <button type="button" disabled={activateMutation.isPending} onClick={() => activateMutation.mutate(branch.id)} className="font-medium text-emerald-700 hover:text-emerald-900 disabled:opacity-50">
                              Yeniden etkinleştir
                            </button>
                          ) : null}
                          {branch.status === "ACTIVE" ? (
                            <button
                              type="button"
                              disabled={deactivateMutation.isPending}
                              onClick={() => {
                                if (window.confirm(`${branch.name} şubesini pasife almak istiyor musunuz? Çalışan kayıtlarının geçmiş bağlantıları korunacak.`)) {
                                  deactivateMutation.mutate(branch.id);
                                }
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
