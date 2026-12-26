import { api } from "../../../lib/axios";

export async function getOrganizationSettings() {
  const response = await api.get("/api/v1/organization-settings");
  return response.data;
}

export async function updateOrganizationSettings(settings) {
  const response = await api.put("/api/v1/organization-settings", settings);
  return response.data;
}
