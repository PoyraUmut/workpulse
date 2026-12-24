import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import { useEmployees, useMyTeam } from "../../employee/hooks/useEmployees";
import {
  useDeleteDocument,
  useDocuments,
  useDownloadDocument,
  useUploadDocument,
} from "../hooks/useDocuments";

const CATEGORIES = [
  ["CONTRACT", "Sözleşme"],
  ["CERTIFICATE", "Sertifika"],
  ["DIPLOMA", "Diploma"],
  ["CV", "Özgeçmiş"],
  ["IDENTITY", "Kimlik"],
  ["OTHER", "Diğer"],
];

function readRole(token) {
  try {
    const payload = token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    const decoded = atob(payload);
    return JSON.parse(decoded.padEnd(Math.ceil(decoded.length / 4) * 4, "=")).role ?? null;
  } catch {
    return null;
  }
}

function formatSize(size) {
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
  return `${(size / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(value) {
  return value ? new Date(value).toLocaleString("tr-TR") : "—";
}

function categoryLabel(category) {
  return CATEGORIES.find(([value]) => value === category)?.[1] ?? category;
}

export default function DocumentPage() {
  const token = useSelector((state) => state.auth.session?.accessToken ?? "");
  const role = useMemo(() => readRole(token), [token]);
  const isAdmin = role === "ADMIN";
  const isManager = role === "MANAGER";
  const isEmployee = role === "EMPLOYEE";
  const canAccess = isAdmin || isManager || isEmployee;
  const documentsQuery = useDocuments(canAccess);
  const employeesQuery = useEmployees(isAdmin);
  const teamQuery = useMyTeam(isManager);
  const uploadMutation = useUploadDocument();
  const downloadMutation = useDownloadDocument();
  const deleteMutation = useDeleteDocument();
  const [employeeId, setEmployeeId] = useState("");
  const [category, setCategory] = useState("OTHER");
  const [file, setFile] = useState(null);
  const [formError, setFormError] = useState("");
  const documents = documentsQuery.data?.content ?? [];
  const employees = isAdmin
    ? (employeesQuery.data?.content ?? [])
    : (teamQuery.data?.content ?? []);
  const categories = isManager
    ? CATEGORIES.filter(([value]) => value !== "CONTRACT" && value !== "IDENTITY")
    : CATEGORIES;

  const submit = (event) => {
    event.preventDefault();
    setFormError("");
    if (!file) {
      setFormError("Yüklemek için bir dosya seçin.");
      return;
    }
    if (file.size === 0 || file.size > 10 * 1024 * 1024) {
      setFormError("Dosya boş olamaz ve 10 MB sınırını aşamaz.");
      return;
    }
    if (!isEmployee && !employeeId) {
      setFormError("Belgenin ait olduğu çalışanı seçin.");
      return;
    }
    uploadMutation.mutate(
      { file, employeeId: isEmployee ? null : employeeId, category },
      {
        onSuccess: () => {
          setFile(null);
          setEmployeeId("");
          setCategory("OTHER");
          event.target.reset();
        },
        onError: (error) => setFormError(error.response?.data?.message ?? "Belge yüklenemedi."),
      }
    );
  };

  const download = async (document) => {
    try {
      const response = await downloadMutation.mutateAsync(document.id);
      const url = URL.createObjectURL(response.data);
      const anchor = window.document.createElement("a");
      anchor.href = url;
      anchor.download = document.fileName;
      window.document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      URL.revokeObjectURL(url);
    } catch {
      setFormError("Belge indirilemedi. Erişim yetkinizi kontrol edin.");
    }
  };

  if (!canAccess) {
    return (
      <section className="rounded-xl border border-amber-200 bg-amber-50 p-6">
        <h1 className="font-semibold text-amber-900">Belge erişimi kısıtlı</h1>
        <p className="mt-2 text-sm text-amber-800">Bu alana erişim yetkiniz bulunmuyor.</p>
      </section>
    );
  }

  const loading = documentsQuery.isLoading || employeesQuery.isLoading || teamQuery.isLoading;

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Belgeler</h1>
        <p className="mt-1 text-sm text-slate-500">
          {isEmployee ? "Kendi belgelerinizi görüntüleyin ve yeni belge yükleyin." : "Yetki alanınızdaki çalışan belgelerini yönetin."}
        </p>
      </header>

      <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div>
          <h2 className="font-semibold text-slate-800">Yeni belge yükle</h2>
          <p className="mt-1 text-sm text-slate-500">PDF, PNG, JPEG, DOCX, XLSX veya PPTX · En fazla 10 MB</p>
        </div>
        <div className="grid gap-4 md:grid-cols-3">
          {!isEmployee ? (
            <label className="space-y-1 text-sm text-slate-600">
              <span>Çalışan</span>
              <select required value={employeeId} onChange={(event) => setEmployeeId(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
                <option value="">Çalışan seçin</option>
                {employees.filter((employee) => employee.status === "ACTIVE").map((employee) => (
                  <option key={employee.id} value={employee.id}>{employee.firstName} {employee.lastName}</option>
                ))}
              </select>
            </label>
          ) : null}
          <label className="space-y-1 text-sm text-slate-600">
            <span>Belge kategorisi</span>
            <select value={category} onChange={(event) => setCategory(event.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2.5">
              {categories.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
          </label>
          <label className="space-y-1 text-sm text-slate-600">
            <span>Dosya</span>
            <input required type="file" accept=".pdf,.png,.jpg,.jpeg,.docx,.xlsx,.pptx" onChange={(event) => setFile(event.target.files?.[0] ?? null)} className="w-full rounded-lg border border-slate-300 px-3 py-2" />
          </label>
        </div>
        {formError ? <p role="alert" className="text-sm text-red-700">{formError}</p> : null}
        {uploadMutation.error && !formError ? <p role="alert" className="text-sm text-red-700">{uploadMutation.error.response?.data?.message ?? "Belge yüklenemedi."}</p> : null}
        <button type="submit" disabled={uploadMutation.isPending || (!isEmployee && employees.length === 0)} className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50">
          {uploadMutation.isPending ? "Yükleniyor..." : "Belge yükle"}
        </button>
      </form>

      <section className="space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold text-slate-800">{isEmployee ? "Belgelerim" : "Çalışan belgeleri"}</h2>
          <span className="text-sm text-slate-500">{documents.length} kayıt</span>
        </div>
        {loading ? (
          <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />
        ) : documentsQuery.error ? (
          <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">{documentsQuery.error.response?.data?.message ?? "Belgeler yüklenemedi."}</div>
        ) : documents.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Henüz görüntülenebilir belge bulunmuyor.</div>
        ) : (
          <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
            <table className="w-full min-w-[720px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
                <tr>
                  {!isEmployee ? <th className="px-5 py-3">Çalışan</th> : null}
                  <th className="px-5 py-3">Dosya</th>
                  <th className="px-5 py-3">Kategori</th>
                  <th className="px-5 py-3">Boyut</th>
                  <th className="px-5 py-3">Yüklenme</th>
                  <th className="px-5 py-3">İşlem</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {documents.map((document) => (
                  <tr key={document.id}>
                    {!isEmployee ? <td className="px-5 py-4 text-slate-700">{document.employeeName}</td> : null}
                    <td className="px-5 py-4 font-medium text-slate-800">{document.fileName}</td>
                    <td className="px-5 py-4 text-slate-600">{categoryLabel(document.category)}</td>
                    <td className="px-5 py-4 text-slate-600">{formatSize(document.fileSize)}</td>
                    <td className="px-5 py-4 text-slate-600">{formatDate(document.createdAt)}</td>
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-2">
                        <button type="button" onClick={() => download(document)} disabled={downloadMutation.isPending} className="rounded-md border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50">İndir</button>
                        {isAdmin ? <button type="button" onClick={() => { if (window.confirm("Bu belge kalıcı olarak silinsin mi?")) deleteMutation.mutate(document.id); }} disabled={deleteMutation.isPending} className="rounded-md border border-red-200 px-3 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50">Sil</button> : null}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {deleteMutation.error ? <p role="alert" className="text-sm text-red-700">{deleteMutation.error.response?.data?.message ?? "Belge silinemedi."}</p> : null}
      </section>
    </div>
  );
}
