import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  getCurrentSubscription,
  scheduleSubscriptionCancellation,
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
