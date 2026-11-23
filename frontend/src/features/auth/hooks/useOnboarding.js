import { useMutation } from "@tanstack/react-query";

import { onboardWorkspace } from "../services/authService";

export function useOnboarding() {
  return useMutation({
    mutationFn: onboardWorkspace,
  });
}
