import { api } from "../../../lib/axios";

export async function getDocuments() {
  const response = await api.get("/api/v1/documents", {
    params: { page: 0, size: 100, sort: "createdAt,desc" },
  });
  return response.data;
}

export async function uploadDocument({ file, employeeId, category }) {
  const formData = new FormData();
  formData.append("file", file);
  formData.append(
    "request",
    new Blob([JSON.stringify({ employeeId: employeeId || null, category })], {
      type: "application/json",
    })
  );
  const response = await api.post("/api/v1/documents", formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });
  return response.data;
}

export async function downloadDocument(id) {
  const response = await api.get(`/api/v1/documents/${id}/download`, {
    responseType: "blob",
  });
  return response;
}

export async function deleteDocument(id) {
  await api.delete(`/api/v1/documents/${id}`);
}
