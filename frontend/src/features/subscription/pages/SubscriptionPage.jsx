import { useState } from "react";
import { downloadOrganizationExport } from "../api/subscriptionApi";

import {
  useMySubscriptionPayments,
  useScheduleSubscriptionCancellation,
  useSubmitSubscriptionPayment,
  useSubscription,
} from "../hooks/useSubscription";

function formatDate(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "long",
    timeStyle: "short",
  }).format(new Date(value));
}

function formatMoney(value, currency) {
  return new Intl.NumberFormat("tr-TR", {
    style: "currency",
    currency: currency || "TRY",
  }).format(Number(value));
}

const statusLabels = {
  TRIALING: "Ücretsiz deneme",
  ACTIVE: "Aktif",
  PAST_DUE: "Ödeme bekleniyor",
  EXPIRED: "Süresi doldu",
  CANCELLED: "İptal edildi",
};

const paymentStatusLabels = {
  PENDING: "İnceleniyor",
  APPROVED: "Onaylandı",
  REJECTED: "Reddedildi",
};

export default function SubscriptionPage() {
  const [planCode, setPlanCode] = useState("");
  const [billingPeriod, setBillingPeriod] = useState("MONTHLY");
  const [amount, setAmount] = useState("");
  const [transferReference, setTransferReference] = useState("");
  const [note, setNote] = useState("");
  const [isExporting, setIsExporting] = useState(false);
  const [exportError, setExportError] = useState("");
  const subscriptionQuery = useSubscription();
  const paymentsQuery = useMySubscriptionPayments();
  const cancelMutation = useScheduleSubscriptionCancellation();
  const submitPaymentMutation = useSubmitSubscriptionPayment();
  const subscription = subscriptionQuery.data;

  if (subscriptionQuery.isLoading) {
    return <div className="h-40 animate-pulse rounded-xl border border-slate-200 bg-white" />;
  }

  if (subscriptionQuery.error) {
    return (
      <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">
        {subscriptionQuery.error.response?.data?.message ?? "Abonelik bilgileri yüklenemedi."}
      </div>
    );
  }

  const hasPendingPayment = paymentsQuery.data?.some((payment) => payment.status === "PENDING") ?? false;

  function handlePaymentSubmit(event) {
    event.preventDefault();
    submitPaymentMutation.mutate({
      planCode: planCode.trim(),
      billingPeriod,
      amount,
      transferReference: transferReference.trim(),
      note: note.trim() || null,
    }, {
      onSuccess: () => {
        setTransferReference("");
        setNote("");
      },
    });
  }

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Abonelik ve Plan</h1>
        <p className="mt-1 text-sm text-slate-500">WorkPulse aboneliğinizi ve ödeme bildirimlerinizi yönetin.</p>
      </header>

      <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <p className="text-sm text-slate-500">Mevcut plan</p>
            <h2 className="mt-1 text-xl font-semibold text-slate-900">
              {subscription.planCode === "TRIAL" ? "30 Günlük Ücretsiz Deneme" : subscription.planCode}
            </h2>
          </div>
          <span className="rounded-full bg-blue-50 px-3 py-1.5 text-sm font-semibold text-blue-700">
            {statusLabels[subscription.status] ?? subscription.status}
          </span>
        </div>

        {subscription.status === "TRIALING" ? (
          <div className="mt-6 rounded-lg bg-slate-50 p-5">
            <p className="text-sm text-slate-500">Deneme süresinde kalan</p>
            <p className="mt-1 text-3xl font-bold text-slate-900">{subscription.daysRemaining} gün</p>
            <p className="mt-2 text-sm text-slate-500">Deneme bitişi: {formatDate(subscription.trialEndsAt)}</p>
          </div>
        ) : (
          <div className="mt-6 rounded-lg bg-slate-50 p-5">
            <p className="text-sm text-slate-500">Mevcut dönem bitişi</p>
            <p className="mt-1 font-semibold text-slate-900">{formatDate(subscription.currentPeriodEnd)}</p>
          </div>
        )}

        {subscription.cancelAtPeriodEnd ? (
          <p className="mt-5 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
            Aboneliğiniz dönem sonunda sona erecek şekilde planlandı. Dönem sonuna kadar erişiminiz devam eder.
          </p>
        ) : null}

        {["TRIALING", "ACTIVE"].includes(subscription.status) && !subscription.cancelAtPeriodEnd ? (
          <div className="mt-6 border-t border-slate-100 pt-5">
            {cancelMutation.error ? (
              <p role="alert" className="mb-3 text-sm text-red-700">
                {cancelMutation.error.response?.data?.message ?? "İptal talebi oluşturulamadı."}
              </p>
            ) : null}
            <button
              type="button"
              onClick={() => {
                if (window.confirm("Aboneliği mevcut dönem sonunda iptal etmek istiyor musunuz?")) {
                  cancelMutation.mutate();
                }
              }}
              disabled={cancelMutation.isPending}
              className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              {cancelMutation.isPending ? "İşleniyor..." : "Dönem sonunda iptal et"}
            </button>
          </div>
        ) : null}
      </section>

      {["EXPIRED", "CANCELLED"].includes(subscription.status) ? (
        <section className="rounded-xl border border-amber-200 bg-amber-50 p-6">
          <h2 className="font-semibold text-amber-900">Şirket verilerinizi dışa aktarın</h2>
          <p className="mt-2 text-sm leading-6 text-amber-800">
            Abonelik sona ermiş olsa da şirket sahibi; çalışanları, izinleri, puantajı, vardiyaları, bordroları ve yüklenen belgeleri ZIP arşivi olarak indirebilir.
          </p>
          {exportError ? <p role="alert" className="mt-3 text-sm text-red-700">{exportError}</p> : null}
          <button
            type="button"
            disabled={isExporting}
            onClick={async () => {
              setIsExporting(true);
              setExportError("");
              try {
                await downloadOrganizationExport();
              } catch {
                setExportError("Veri arşivi oluşturulamadı. Bu işlem yalnızca şirket sahibi tarafından yapılabilir.");
              } finally {
                setIsExporting(false);
              }
            }}
            className="mt-4 rounded-lg bg-amber-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-amber-800 disabled:opacity-50"
          >
            {isExporting ? "Arşiv hazırlanıyor..." : "Şirket verilerini indir (.zip)"}
          </button>
        </section>
      ) : null}

      <section className="rounded-xl border border-slate-200 bg-white p-6">
        <h2 className="font-semibold text-slate-800">Banka havalesi bildirimi</h2>
        <p className="mt-2 text-sm leading-6 text-slate-500">
          Havale yaptıktan sonra ödeme bilgilerini iletin. Bildirim, WorkPulse platform yöneticisi tarafından kontrol edilir. Onay verilmeden ücretli abonelik etkinleşmez. Havale hesap bilgileri işletmeye ayrıca iletilir.
        </p>

        {hasPendingPayment ? (
          <p className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
            İncelenmekte olan bir ödeme bildiriminiz var. Yeni bildirim göndermek için mevcut incelemenin sonuçlanmasını bekleyin.
          </p>
        ) : (
          <form onSubmit={handlePaymentSubmit} className="mt-5 grid gap-4 sm:grid-cols-2">
            <label className="grid gap-1.5 text-sm font-medium text-slate-700">
              Paket kodu
              <input
                required
                maxLength={30}
                value={planCode}
                onChange={(event) => setPlanCode(event.target.value)}
                placeholder="Size iletilen paket kodu"
                className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
              />
            </label>
            <label className="grid gap-1.5 text-sm font-medium text-slate-700">
              Dönem
              <select
                value={billingPeriod}
                onChange={(event) => setBillingPeriod(event.target.value)}
                className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
              >
                <option value="MONTHLY">Aylık</option>
                <option value="YEARLY">Yıllık</option>
              </select>
            </label>
            <label className="grid gap-1.5 text-sm font-medium text-slate-700">
              Gönderilen tutar
              <input
                required
                type="number"
                min="0.01"
                step="0.01"
                value={amount}
                onChange={(event) => setAmount(event.target.value)}
                placeholder="0,00"
                className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
              />
            </label>
            <label className="grid gap-1.5 text-sm font-medium text-slate-700">
              Havale / EFT referans numarası
              <input
                required
                maxLength={100}
                value={transferReference}
                onChange={(event) => setTransferReference(event.target.value)}
                className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
              />
            </label>
            <label className="grid gap-1.5 text-sm font-medium text-slate-700 sm:col-span-2">
              Açıklama (isteğe bağlı)
              <textarea
                maxLength={500}
                rows={2}
                value={note}
                onChange={(event) => setNote(event.target.value)}
                className="rounded-lg border border-slate-300 px-3 py-2.5 font-normal"
              />
            </label>
            {submitPaymentMutation.error ? (
              <p role="alert" className="text-sm text-red-700 sm:col-span-2">
                {submitPaymentMutation.error.response?.data?.message ?? "Ödeme bildirimi gönderilemedi."}
              </p>
            ) : null}
            <div className="sm:col-span-2">
              <button
                type="submit"
                disabled={submitPaymentMutation.isPending || !planCode.trim() || !transferReference.trim()}
                className="rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
              >
                {submitPaymentMutation.isPending ? "Gönderiliyor..." : "Ödeme bildirimi gönder"}
              </button>
            </div>
          </form>
        )}
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-6">
        <h2 className="font-semibold text-slate-800">Ödeme geçmişi</h2>
        {paymentsQuery.isLoading ? (
          <p className="mt-4 text-sm text-slate-500">Ödemeler yükleniyor...</p>
        ) : paymentsQuery.error ? (
          <p role="alert" className="mt-4 text-sm text-red-700">Ödeme geçmişi yüklenemedi.</p>
        ) : paymentsQuery.data?.length ? (
          <div className="mt-4 divide-y divide-slate-100">
            {paymentsQuery.data.map((payment) => (
              <div key={payment.id} className="flex flex-wrap items-center justify-between gap-3 py-4 first:pt-0 last:pb-0">
                <div>
                  <p className="font-medium text-slate-800">{payment.planCode} · {payment.billingPeriod === "YEARLY" ? "Yıllık" : "Aylık"}</p>
                  <p className="mt-1 text-xs text-slate-500">{formatDate(payment.createdAt)} · Referans: {payment.transferReference}</p>
                  {payment.reviewNote ? <p className="mt-1 text-xs text-slate-500">{payment.reviewNote}</p> : null}
                  {payment.status === "APPROVED" ? (
                    <p className="mt-1 text-xs text-slate-500">
                      Faturalandırılan çalışan: {payment.employeeCountSnapshot ?? "Dönem başlangıcında hesaplanacak"}
                      {payment.periodStart ? " · Dönem: " + formatDate(payment.periodStart) + " – " + formatDate(payment.periodEnd) : ""}
                    </p>
                  ) : null}
                </div>
                <div className="text-right">
                  <p className="font-semibold text-slate-800">{formatMoney(payment.amount, payment.currency)}</p>
                  <p className="mt-1 text-xs text-slate-500">{paymentStatusLabels[payment.status] ?? payment.status}</p>
                </div>
              </div>
            ))}
          </div>
        ) : (
          <p className="mt-3 text-sm text-slate-500">Henüz ödeme bildirimi bulunmuyor.</p>
        )}
      </section>
    </div>
  );
}
