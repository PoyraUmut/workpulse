import { useMyTeam } from "../hooks/useEmployees";

function formatDate(value) {
  return new Intl.DateTimeFormat("tr-TR", { dateStyle: "medium" }).format(new Date(value + "T00:00:00"));
}

const statusLabels = {
  ACTIVE: "Aktif",
  ON_LEAVE: "İzinde",
  INACTIVE: "Pasif",
};

export default function ManagerTeamPage() {
  const teamQuery = useMyTeam();
  const employees = teamQuery.data?.content ?? [];

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Ekibim</h1>
        <p className="mt-1 text-sm text-slate-500">Yalnızca doğrudan size bağlı çalışanları görüntülersiniz.</p>
      </header>
      {teamQuery.isLoading ? (
        <div className="h-48 animate-pulse rounded-xl border border-slate-200 bg-white" />
      ) : teamQuery.error ? (
        <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
          {teamQuery.error.response?.data?.message ?? "Ekip bilgileri yüklenemedi."}
        </div>
      ) : employees.length === 0 ? (
        <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          Henüz size bağlı çalışan bulunmuyor.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white shadow-sm">
          <table className="w-full min-w-[700px] text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3 font-semibold">Çalışan</th>
                <th className="px-5 py-3 font-semibold">Pozisyon</th>
                <th className="px-5 py-3 font-semibold">İşe giriş</th>
                <th className="px-5 py-3 font-semibold">Durum</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {employees.map((employee) => (
                <tr key={employee.id}>
                  <td className="px-5 py-4">
                    <p className="font-medium text-slate-800">{employee.firstName} {employee.lastName}</p>
                    <p className="mt-1 text-xs text-slate-500">{employee.email}</p>
                  </td>
                  <td className="px-5 py-4 text-slate-600">{employee.jobTitle}</td>
                  <td className="px-5 py-4 text-slate-600">{formatDate(employee.hireDate)}</td>
                  <td className="px-5 py-4 text-slate-600">{statusLabels[employee.status] ?? employee.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
