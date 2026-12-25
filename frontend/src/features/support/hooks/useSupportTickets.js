import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createSupportTicket,
  getSupportTicketMessages,
  getSupportTickets,
  replyToSupportTicket,
  updateSupportTicketStatus,
} from "../api/supportApi";

export function useSupportTickets(isPlatform) {
  return useQuery({
    queryKey: ["support-tickets", isPlatform ? "platform" : "organization"],
    queryFn: () => getSupportTickets(isPlatform),
  });
}

export function useSupportTicketMessages(ticketId, isPlatform) {
  return useQuery({
    queryKey: ["support-tickets", ticketId, "messages"],
    queryFn: () => getSupportTicketMessages(ticketId, isPlatform),
    enabled: Boolean(ticketId),
  });
}

export function useCreateSupportTicket() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createSupportTicket,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["support-tickets", "organization"] });
    },
  });
}

export function useReplyToSupportTicket(isPlatform) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ ticketId, message }) => replyToSupportTicket({ ticketId, message, isPlatform }),
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["support-tickets"] });
      queryClient.invalidateQueries({ queryKey: ["support-tickets", variables.ticketId, "messages"] });
    },
  });
}

export function useUpdateSupportTicketStatus() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: updateSupportTicketStatus,
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ["support-tickets"] });
      queryClient.invalidateQueries({ queryKey: ["support-tickets", variables.ticketId, "messages"] });
    },
  });
}
