import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import {
  useApproveLeaveRequest,
  useCancelOwnLeaveRequest,
  useCreateOwnLeaveRequest,
  useLeaveRequests,
  useOwnLeaveBalance,
  useRejectLeaveRequest,
} from "../hooks/useLeaveRequests";

const LEAVE_TYPES = [
  ["ANNUAL", "Yıllık izin"],
  ["SICK", "Hastalık izni"],
  ["MATERNITY", "Doğum izni"],
  ["PATERNITY", "Babalık izni"],
  ["UNPAID", "Ücretsiz izin"],
  ["BEREAVEMENT", "Vefat izni"],
  ["OTHER", "Diğer"],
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

function getLocalDateValue() {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
  }).format(new Date(`${value}T00:00:00`));
}

function statusLabel(status) {
  return {
    PENDING: "Bekliyor",
    APPROVED: "Onaylandı",
    REJECTED: "Reddedildi",
    CANCELLED: "İptal edildi",
  }[status] ?? status;
}

function StatusBadge({ status }) {
  const styles = {
    PENDING: "bg-amber-50 text-amber-700",
    APPROVED: "bg-emerald-50 text-emerald-700",
    REJECTED: "bg-red-50 text-red-700",
    CANCELLED: "bg-slate-100 text-slate-600",
  };

  return (
    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${styles[status] ?? "bg-slate-100 text-slate-700"}`}>
      {statusLabel(status)}
    </span>
  );
}

function LeaveRequestForm({ onSubmit, isPending }) {
  const [leaveType, setLeaveType] = useState("ANNUAL");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");

  const submit = (event) => {
    event.preventDefault();
    setError("");

    if (!startDate || !endDate) {
      setError("Başlangıç ve bitiş tarihlerini seçin.");
      return;
    }

    if (endDate < startDate) {
      setError("Bitiş tarihi başlangıç tarihinden önce olamaz.");
      return;
    }

    onSubmit(
      { leaveType, startDate, endDate, reason: reason.trim() || null },
      {
        onSuccess: () => {
          setStartDate("");
          setEndDate("");
          setReason("");
        },
        onError: (requestError) => {
          setError(
            requestError.response?.data?.message ??
              "İzin talebiniz gönderilemedi."
          );
        },
      }
    );
  };

  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div>
        <h2 className="font-semibold text-slate-800">İzin talebi oluştur</h2>
        <p className="mt-1 text-sm text-slate-500">Yöneticinize veya İK ekibine izin talebi gönderin.</p>
      </div>

      {error ? (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">
          {error}
        </p>
      ) : null}

      <label className="block">
        <span className="mb-1.5 block text-sm font-medium text-slate-700">İzin türü</span>
        <select
          value={leaveType}
          onChange={(event) => setLeaveType(event.target.value)}
          className="w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-blue-600"
        >
          {LEAVE_TYPES.map(([value, label]) => (
            <option key={value} value={value}>{label}</option>
          ))}
        </select>
      </label>

      <div className="grid gap-3 sm:grid-cols-2">
        <Input
          label="Başlangıç tarihi"
          type="date"
          value={startDate}
          onChange={(event) => setStartDate(event.target.value)}
          min={getLocalDateValue()}
          required
        />
        <Input
          label="Bitiş tarihi"
          type="date"
          value={endDate}
          onChange={(event) => setEndDate(event.target.value)}
          min={startDate || new Date().toLocaleDateString("en-CA")}
          required
        />
      </div>

      <label className="block">
        <span className="mb-1.5 block text-sm font-medium text-slate-700">Açıklama (isteğe bağlı)</span>
        <textarea
          value={reason}
          onChange={(event) => setReason(event.target.value)}
          maxLength={500}
          rows={3}
          className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-blue-600"
          placeholder="Onaylayacak kişiye kısa bir not ekleyin"
        />
      </label>

      <Button type="submit" disabled={isPending}>
        {isPending ? "Gönderiliyor..." : "Talep gönder"}
      </Button>
    </form>
  );
}

export default function LeavePage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const isEmployee = role === "EMPLOYEE";
  const canDecide = role === "ADMIN" || role === "SUPER_ADMIN" || role === "MANAGER";
  const canAccess = isEmployee || canDecide;

  const requestsQuery = useLeaveRequests(isEmployee, canAccess);
  const balanceQuery = useOwnLeaveBalance(isEmployee);
  const createMutation = useCreateOwnLeaveRequest();
  const approveMutation = useApproveLeaveRequest();
  const rejectMutation = useRejectLeaveRequest();
  const cancelMutation = useCancelOwnLeaveRequest();

  const requests = requestsQuery.data?.content ?? [];
  const pendingCount = requests.filter((request) => request.status === "PENDING").length;

  if (!canAccess) {
    return (
      <section className="rounded-xl border border-amber-200 bg-amber-50 p-6">
        <h1 className="font-semibold text-amber-900">Bu sayfaya erişim yetkiniz yok</h1>
        <p className="mt-2 text-sm text-amber-800">Kendi izin talepleriniz veya kurum izin yönetimi için hesabınıza uygun yetki bulunamadı.</p>
      </section>
    );
  }

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">İzin Yönetimi</h1>
        <p className="mt-1 text-sm text-slate-500">
          {isEmployee
            ? "İzin taleplerinizi oluşturun ve durumlarını takip edin."
            : "Şirket çalışanlarının izin taleplerini inceleyin."}
        </p>
      </header>

      {isEmployee ? (
        <div className="grid gap-6 xl:grid-cols-[minmax(280px,0.8fr)_minmax(0,1.5fr)]">
          <div className="space-y-4">
            <LeaveRequestForm
              onSubmit={(request, callbacks) => createMutation.mutate(request, callbacks)}
              isPending={createMutation.isPending}
            />
            <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="font-semibold text-slate-800">Yıllık izin bakiyem</h2>
                  <p className="mt-1 text-sm text-slate-500">{balanceQuery.data?.leaveYear ?? new Date().getFullYear()} yılı</p>
                </div>
                <span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-700">Güncel bakiye</span>
              </div>
              {balanceQuery.isLoading ? (
                <div className="mt-4 h-12 animate-pulse rounded-lg bg-slate-100" />
              ) : balanceQuery.error ? (
                <p className="mt-3 text-sm text-red-600">{balanceQuery.error.response?.data?.message ?? "İzin bakiyesi yüklenemedi."}</p>
              ) : (
                <>
                  <p className="mt-3 text-3xl font-semibold text-slate-900">{balanceQuery.data?.remainingDays ?? 0} gün</p>
                  <div className="mt-4 grid grid-cols-3 gap-2 text-sm">
                    <div><p className="text-slate-500">Hak ediş</p><p className="font-semibold">{balanceQuery.data?.entitlementDays ?? 0}</p></div>
                    <div><p className="text-slate-500">Devreden</p><p className="font-semibold">{balanceQuery.data?.carryOverDays ?? 0}</p></div>
                    <div><p className="text-slate-500">Kullanılan</p><p className="font-semibold">{balanceQuery.data?.usedDays ?? 0}</p></div>
                  </div>
                </>
              )}
            </section>
          </div>
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold text-slate-800">İzin taleplerim</h2>
              <span className="text-sm text-slate-500">{requests.length} toplam</span>
            </div>
            <LeaveRequestList
              requests={requests}
              isLoading={requestsQuery.isLoading}
              error={requestsQuery.error}
              onCancel={(id) => cancelMutation.mutate(id)}
              isCancelling={cancelMutation.isPending}
            />
          </section>
        </div>
      ) : (
        <section className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Bekleyen talepler</p>
              <p className="mt-2 text-3xl font-semibold text-slate-800">{pendingCount}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Tüm talepler</p>
              <p className="mt-2 text-3xl font-semibold text-slate-800">{requests.length}</p>
            </div>
          </div>
          <LeaveRequestList
            requests={requests}
            isLoading={requestsQuery.isLoading}
            error={requestsQuery.error}
            canDecide={canDecide}
            onOnayla={(id) => approveMutation.mutate(id)}
            onReddet={(id) => rejectMutation.mutate(id)}
            isDeciding={approveMutation.isPending || rejectMutation.isPending}
          />
        </section>
      )}
    </div>
  );
}

function LeaveRequestList({
  requests,
  isLoading,
  error,
  canDecide = false,
  onOnayla,
  onReddet,
  isDeciding = false,
  onCancel,
  isCancelling = false,
}) {
  if (isLoading) {
    return <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />;
  }

  if (error) {
    return (
      <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
        {error.response?.data?.message ?? "İzin talepleri yüklenemedi."}
      </div>
    );
  }

  if (requests.length === 0) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        İzin talebi bulunamadı.
      </div>
    );
  }

  return (
    <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
      <div className="divide-y divide-slate-100">
        {requests.map((request) => (
          <article key={request.id} className="space-y-3 p-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h3 className="font-semibold text-slate-800">
                  {request.employeeName}
                </h3>
                <p className="mt-1 text-sm text-slate-500">
                  {LEAVE_TYPES.find(([value]) => value === request.leaveType)?.[1] ?? request.leaveType}
                </p>
              </div>
              <StatusBadge status={request.status} />
            </div>

            <div className="flex flex-wrap gap-x-5 gap-y-2 text-sm text-slate-600">
              <span>{formatDate(request.startDate)} – {formatDate(request.endDate)}</span>
              <span>{request.totalDays} gün</span>
            </div>

            {request.reason ? (
              <p className="text-sm text-slate-500">{request.reason}</p>
            ) : null}

            {request.approvedByName ? (
              <p className="text-xs text-slate-500">
                Onaylayan: {request.approvedByName}
              </p>
            ) : null}

            {!canDecide && onCancel && ["PENDING", "APPROVED"].includes(request.status) && request.startDate > getLocalDateValue() ? (
              <div className="pt-1">
                <button
                  type="button"
                  disabled={isCancelling}
                  onClick={() => onCancel(request.id)}
                  className="rounded-lg border border-red-200 px-4 py-2 text-sm font-medium text-red-700 transition hover:bg-red-50 disabled:opacity-50"
                >
                  {isCancelling ? "İptal ediliyor..." : "İzin talebini iptal et"}
                </button>
              </div>
            ) : null}

            {canDecide && request.status === "PENDING" ? (
              <div className="flex flex-wrap gap-2 pt-1">
                <button
                  type="button"
                  disabled={isDeciding}
                  onClick={() => onOnayla(request.id)}
                  className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-emerald-700 disabled:opacity-50"
                >
                  Onayla
                </button>
                <button
                  type="button"
                  disabled={isDeciding}
                  onClick={() => onReddet(request.id)}
                  className="rounded-lg border border-red-200 px-4 py-2 text-sm font-medium text-red-700 transition hover:bg-red-50 disabled:opacity-50"
                >
                  Reddet
                </button>
              </div>
            ) : null}
          </article>
        ))}
      </div>
    </div>
  );
}
