import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  deleteDocument,
  downloadDocument,
  getDocuments,
  uploadDocument,
} from "../api/documentApi";

export function useDocuments(enabled = true) {
  return useQuery({
    queryKey: ["documents"],
    queryFn: getDocuments,
    enabled,
  });
}

export function useUploadDocument() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: uploadDocument,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["documents"] }),
  });
}

export function useDownloadDocument() {
  return useMutation({ mutationFn: downloadDocument });
}

export function useDeleteDocument() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: deleteDocument,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["documents"] }),
  });
}
