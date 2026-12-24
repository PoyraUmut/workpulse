import { useSubscription, useScheduleSubscriptionCancellation } from "../hooks/useSubscription";

function formatDate(value) {
  if (!value) return "—";
  return new Intl.DateTimeFormat("tr-TR", {
    dateStyle: "long",
    timeStyle: "short",
  }).format(new Date(value));
}

const statusLabels = {
  TRIALING: "Ücretsiz deneme",
  ACTIVE: "Aktif",
  PAST_DUE: "Ödeme bekleniyor",
  EXPIRED: "Süresi doldu",
  CANCELLED: "İptal edildi",
};

export default function SubscriptionPage() {
  const subscriptionQuery = useSubscription();
  const cancelMutation = useScheduleSubscriptionCancellation();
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

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header>
        <h1 className="text-2xl font-semibold text-slate-800">Abonelik ve Plan</h1>
        <p className="mt-1 text-sm text-slate-500">WorkPulse abonelik durumunuzu ve deneme sürenizi yönetin.</p>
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

        {subscription.status === "TRIALING" && !subscription.cancelAtPeriodEnd ? (
          <div className="mt-6 border-t border-slate-100 pt-5">
            {cancelMutation.error ? (
              <p role="alert" className="mb-3 text-sm text-red-700">
                {cancelMutation.error.response?.data?.message ?? "İptal talebi oluşturulamadı."}
              </p>
            ) : null}
            <button
              type="button"
              onClick={() => {
                if (window.confirm("Ücretsiz denemeyi dönem sonunda iptal etmek istiyor musunuz?")) {
                  cancelMutation.mutate();
                }
              }}
              disabled={cancelMutation.isPending}
              className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              {cancelMutation.isPending ? "İşleniyor..." : "Deneme sonunda iptal et"}
            </button>
          </div>
        ) : null}
      </section>

      <section className="rounded-xl border border-slate-200 bg-white p-6">
        <h2 className="font-semibold text-slate-800">Ödeme ve plan seçenekleri</h2>
        <p className="mt-2 text-sm leading-6 text-slate-500">
          Aylık/yıllık paket fiyatları ve banka havalesiyle ödeme adımları henüz tanımlanmadı. Fiyatlandırma kesinleşmeden ödeme tutarı veya paket limiti gösterilmez.
        </p>
      </section>
    </div>
  );
}
