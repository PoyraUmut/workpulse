import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  getCurrentSubscription,
  scheduleSubscriptionCancellation,
  getMySubscriptionPayments,
  submitSubscriptionPayment,
  getPendingSubscriptionPayments,
  approveSubscriptionPayment,
  rejectSubscriptionPayment,
} from "../api/subscriptionApi";

export function useSubscription() {
  return useQuery({
    queryKey: ["subscription"],
    queryFn: getCurrentSubscription,
  });
}

export function useScheduleSubscriptionCancellation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: scheduleSubscriptionCancellation,
    onSuccess: (subscription) => {
      queryClient.setQueryData(["subscription"], subscription);
    },
  });
}

export function useMySubscriptionPayments() {
  return useQuery({
    queryKey: ["subscription-payments", "mine"],
    queryFn: getMySubscriptionPayments,
  });
}

export function useSubmitSubscriptionPayment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: submitSubscriptionPayment,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["subscription-payments", "mine"] });
    },
  });
}

export function usePendingSubscriptionPayments() {
  return useQuery({
    queryKey: ["subscription-payments", "pending"],
    queryFn: getPendingSubscriptionPayments,
  });
}

export function useReviewSubscriptionPayment() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ paymentId, payload }) => approveSubscriptionPayment(paymentId, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["subscription-payments", "pending"] });
    },
  });
}

export function useRejectSubscriptionPayment() {
  const queryClient = useQueryClient();
  const queryClient2 = queryClient;
  return useMutation({
    mutationFn: ({ paymentId, reviewNote }) => rejectSubscriptionPayment(paymentId, reviewNote),
    onSuccess: () => {
      queryClient2.invalidateQueries({ queryKey: ["subscription-payments", "pending"] });
    },
  });
}
