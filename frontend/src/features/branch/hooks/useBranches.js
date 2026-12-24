import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  createBranch,
  activateBranch,
  deactivateBranch,
  getBranches,
  updateBranch,
} from "../api/branchApi";

export function useBranches(enabled = true) {
  return useQuery({
    queryKey: ["branches"],
    queryFn: getBranches,
    enabled,
  });
}

export function useCreateBranch() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: createBranch,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["branches"] }),
  });
}

export function useUpdateBranch() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: updateBranch,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["branches"] }),
  });
}

export function useActivateBranch() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: activateBranch,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["branches"] }),
  });
}

export function useDeactivateBranch() {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: deactivateBranch,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["branches"] });
      queryClient.invalidateQueries({ queryKey: ["employees"] });
    },
  });
}
