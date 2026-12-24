import { useState } from "react";

import {
  usePendingSubscriptionPayments,
  useRejectSubscriptionPayment,
  useReviewSubscriptionPayment,
} from "../hooks/useSubscription";

function formatDate(value) {
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "medium",
    timeStyle: "short",
  }).format(new Date(value));
}

function formatMoney(value, currency) {
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: currency || "TRY",
  }).format(Number(value));
}

export default function PlatformPaymentReviewPage() {
  const [reviews, setReviews] = useState({});
  const paymentsQuery = usePendingSubscriptionPayments();
  const approveMutation = useReviewSubscriptionPayment();
  const rejectMutation = useRejectSubscriptionPayment();

  function updateReview(paymentId, field, value) {
    setReviews((current) => ({
      ...current,
      [paymentId]: {
        ...current[paymentId],
        [field]: value,
      },
    }));
  }

  if (paymentsQuery.isLoading) {
    return <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />;
  }

  if (paymentsQuery.error) {
    return <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">Ödeme bildirimleri yüklenemedi.</div>;
  }

  return (
    <div className="mx-auto max-w-5xl space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Ödeme İncelemeleri</h1>
        <p className="mt-1 text-sm text-slate-500">Bekleyen banka havalesi bildirimlerini kontrol edin ve doğrulanan tutarı kaydedin.</p>
      </header>

      {paymentsQuery.data?.length ? paymentsQuery.data.map((payment) => {
        const review = reviews[payment.id] ?? {};
        const isPending = approveMutation.isPending || rejectMutation.isPending;
        return (
          <section key={payment.id} className="space-y-4 rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="text-lg font-semibold text-slate-900">{payment.organizationName}</h2>
                <p className="mt-1 text-sm text-slate-500">{payment.planCode} · {payment.billingPeriod === "YEARLY" ? "Yıllık" : "Aylık"} · {formatDate(payment.createdAt)}</p>
              </div>
              <span className="rounded-full bg-amber-50 px-3 py-1.5 text-sm font-semibold text-amber-800">İnceleniyor</span>
            </div>
            <dl className="grid gap-3 rounded-lg bg-slate-50 p-4 text-sm sm:grid-cols-2">
              <div><dt className="text-slate-500">Bildirilen tutar</dt><dd className="mt-1 font-semibold text-slate-800">{formatMoney(payment.amount, payment.currency)}</dd></div>
              <div><dt className="text-slate-500">Havale referansı</dt><dd className="mt-1 font-semibold text-slate-800">{payment.transferReference}</dd></div>
              <div className="sm:col-span-2"><dt className="text-slate-500">Şirket notu</dt><dd className="mt-1 text-slate-800">{payment.note || "—"}</dd></div>
            </dl>
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="grid gap-1.5 text-sm font-medium text-slate-700">
                Bankadan doğrulanan tutar ({payment.currency})
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={review.verifiedAmount ?? payment.amount}
                  onChange={(event) => updateReview(payment.id, "verifiedAmount", event.target.value)}
                  className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
                />
              </label>
              <label className="grid gap-1.5 text-sm font-medium text-slate-700">
                İnceleme notu
                <input
                  maxLength={500}
                  value={review.reviewNote ?? ""}
                  onChange={(event) => updateReview(payment.id, "reviewNote", event.target.value)}
                  placeholder="İsteğe bağlı açıklama"
                  className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
                />
              </label>
            </div>
            <div className="flex flex-wrap gap-3">
              <button
                type="button"
                disabled={isPending || !Number(review.verifiedAmount ?? payment.amount) || Number(review.verifiedAmount ?? payment.amount) <= 0}
                onClick={() => approveMutation.mutate({
                  paymentId: payment.id,
                  payload: {
                    verifiedAmount: review.verifiedAmount ?? payment.amount,
                    reviewNote: review.reviewNote || null,
                  },
                })}
                className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
              >
                Ödemeyi onayla ve aboneliği etkinleştir
              </button>
              <button
                type="button"
                disabled={isPending}
                onClick={() => rejectMutation.mutate({
                  paymentId: payment.id,
                  reviewNote: review.reviewNote || "Ödeme doğrulanamadı.",
                })}
                className="rounded-lg border border-red-200 px-4 py-2.5 text-sm font-semibold text-red-700 hover:bg-red-50 disabled:opacity-50"
              >
                Reddet
              </button>
            </div>
            {approveMutation.error || rejectMutation.error ? (
              <p role="alert" className="text-sm text-red-700">
                {(approveMutation.error ?? rejectMutation.error).response?.data?.message ?? "Ödeme işlemi tamamlanamadı."}
              </p>
            ) : null}
          </section>
        );
      }) : (
        <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
          İncelenmeyi bekleyen ödeme bildirimi bulunmuyor.
        </div>
      )}
    </div>
  );
}
