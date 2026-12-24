import { api } from "../../../lib/axios";

export async function getBranches() {
  const response = await api.get("/api/v1/branches", {
    params: { page: 0, size: 100, sort: "name,asc" },
  });

  return response.data;
}

export async function createBranch(branch) {
  const response = await api.post("/api/v1/branches", branch);

  return response.data;
}

export async function updateBranch({ id, branch }) {
  const response = await api.put(`/api/v1/branches/${id}`, branch);

  return response.data;
}

export async function deactivateBranch(id) {
  await api.delete(`/api/v1/branches/${id}`);
}

export async function activateBranch(id) {
  const response = await api.patch(`/api/v1/branches/${id}/activate`);
  return response.data;
}
