import { useMemo, useState } from "react";
import { useSelector } from "react-redux";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import {
  useApproveLeaveRequest,
  useCreateOwnLeaveRequest,
  useLeaveRequests,
  useRejectLeaveRequest,
} from "../hooks/useLeaveRequests";

const LEAVE_TYPES = [
  ["ANNUAL", "Annual leave"],
  ["SICK", "Sick leave"],
  ["MATERNITY", "Maternity leave"],
  ["PATERNITY", "Paternity leave"],
  ["UNPAID", "Unpaid leave"],
  ["BEREAVEMENT", "Bereavement leave"],
  ["OTHER", "Other"],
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

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: "medium",
  }).format(new Date(`${value}T00:00:00`));
}

function statusLabel(status) {
  return {
    PENDING: "Pending",
    APPROVED: "Approved",
    REJECTED: "Rejected",
  }[status] ?? status;
}

function StatusBadge({ status }) {
  const styles = {
    PENDING: "bg-amber-50 text-amber-700",
    APPROVED: "bg-emerald-50 text-emerald-700",
    REJECTED: "bg-red-50 text-red-700",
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
      setError("Select both the start and end dates.");
      return;
    }

    if (endDate < startDate) {
      setError("The end date cannot be before the start date.");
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
              "Your leave request could not be submitted."
          );
        },
      }
    );
  };

  return (
    <form onSubmit={submit} className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <div>
        <h2 className="font-semibold text-slate-800">Request leave</h2>
        <p className="mt-1 text-sm text-slate-500">Submit a request for your manager or HR team.</p>
      </div>

      {error ? (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700" role="alert">
          {error}
        </p>
      ) : null}

      <label className="block">
        <span className="mb-1.5 block text-sm font-medium text-slate-700">Leave type</span>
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
          label="Start date"
          type="date"
          value={startDate}
          onChange={(event) => setStartDate(event.target.value)}
          min={new Date().toLocaleDateString("en-CA")}
          required
        />
        <Input
          label="End date"
          type="date"
          value={endDate}
          onChange={(event) => setEndDate(event.target.value)}
          min={startDate || new Date().toLocaleDateString("en-CA")}
          required
        />
      </div>

      <label className="block">
        <span className="mb-1.5 block text-sm font-medium text-slate-700">Reason (optional)</span>
        <textarea
          value={reason}
          onChange={(event) => setReason(event.target.value)}
          maxLength={500}
          rows={3}
          className="w-full rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-blue-600"
          placeholder="Add a short note for your approver"
        />
      </label>

      <Button type="submit" disabled={isPending}>
        {isPending ? "Submitting..." : "Submit request"}
      </Button>
    </form>
  );
}

export default function LeavePage() {
  const session = useSelector((state) => state.auth.session);
  const role = useMemo(() => readRoleFromToken(session?.accessToken ?? ""), [session?.accessToken]);
  const isEmployee = role === "EMPLOYEE";
  const canDecide = role === "ADMIN" || role === "SUPER_ADMIN";

  const requestsQuery = useLeaveRequests(isEmployee);
  const createMutation = useCreateOwnLeaveRequest();
  const approveMutation = useApproveLeaveRequest();
  const rejectMutation = useRejectLeaveRequest();

  const requests = requestsQuery.data?.content ?? [];
  const pendingCount = requests.filter((request) => request.status === "PENDING").length;

  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Leave management</h1>
        <p className="mt-1 text-sm text-slate-500">
          {isEmployee
            ? "Submit leave requests and follow their status."
            : "Review leave requests submitted by employees in your organization."}
        </p>
      </header>

      {isEmployee ? (
        <div className="grid gap-6 xl:grid-cols-[minmax(280px,0.8fr)_minmax(0,1.5fr)]">
          <LeaveRequestForm
            onSubmit={(request, callbacks) => createMutation.mutate(request, callbacks)}
            isPending={createMutation.isPending}
          />
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-semibold text-slate-800">My requests</h2>
              <span className="text-sm text-slate-500">{requests.length} total</span>
            </div>
            <LeaveRequestList
              requests={requests}
              isLoading={requestsQuery.isLoading}
              error={requestsQuery.error}
            />
          </section>
        </div>
      ) : (
        <section className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">Pending requests</p>
              <p className="mt-2 text-3xl font-semibold text-slate-800">{pendingCount}</p>
            </div>
            <div className="rounded-xl border border-slate-200 bg-white p-5">
              <p className="text-sm text-slate-500">All requests</p>
              <p className="mt-2 text-3xl font-semibold text-slate-800">{requests.length}</p>
            </div>
          </div>
          <LeaveRequestList
            requests={requests}
            isLoading={requestsQuery.isLoading}
            error={requestsQuery.error}
            canDecide={canDecide}
            onApprove={(id) => approveMutation.mutate(id)}
            onReject={(id) => rejectMutation.mutate(id)}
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
  onApprove,
  onReject,
  isDeciding = false,
}) {
  if (isLoading) {
    return <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />;
  }

  if (error) {
    return (
      <div className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700" role="alert">
        {error.response?.data?.message ?? "Leave requests could not be loaded."}
      </div>
    );
  }

  if (requests.length === 0) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
        No leave requests found.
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
              <span>{request.totalDays} {request.totalDays === 1 ? "day" : "days"}</span>
            </div>

            {request.reason ? (
              <p className="text-sm text-slate-500">{request.reason}</p>
            ) : null}

            {request.approvedByName ? (
              <p className="text-xs text-slate-500">
                {request.status === "APPROVED" ? "Approved" : "Reviewed"} by {request.approvedByName}
              </p>
            ) : null}

            {canDecide && request.status === "PENDING" ? (
              <div className="flex flex-wrap gap-2 pt-1">
                <button
                  type="button"
                  disabled={isDeciding}
                  onClick={() => onApprove(request.id)}
                  className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-emerald-700 disabled:opacity-50"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={isDeciding}
                  onClick={() => onReject(request.id)}
                  className="rounded-lg border border-red-200 px-4 py-2 text-sm font-medium text-red-700 transition hover:bg-red-50 disabled:opacity-50"
                >
                  Reject
                </button>
              </div>
            ) : null}
          </article>
        ))}
      </div>
    </div>
  );
}
