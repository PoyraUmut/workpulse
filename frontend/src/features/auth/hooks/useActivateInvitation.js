import { useMutation } from "@tanstack/react-query";

import { activateEmployeeInvitation } from "../services/authService";

export function useActivateInvitation() {
  return useMutation({
    mutationFn: activateEmployeeInvitation,
  });
}
