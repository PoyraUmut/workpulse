import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  getOrganizationSettings,
  updateOrganizationSettings,
} from "../api/organizationSettingsApi";

export function useOrganizationSettings() {
  return useQuery({
    queryKey: ["organization-settings"],
    queryFn: getOrganizationSettings,
  });
}

export function useUpdateOrganizationSettings() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: updateOrganizationSettings,
    onSuccess: (settings) => {
      queryClient.setQueryData(["organization-settings"], settings);
    },
  });
}
