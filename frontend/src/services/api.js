import apiClient from "../config/ApiClient";

export async function uploadJobBeforeImage(jobRequestId, file) {
  const formData = new FormData();
  formData.append("file", file);

  const response = await apiClient.post(`/api/images/job/before/${jobRequestId}`, formData, {
    headers: { "Content-Type": "multipart/form-data" },
  });

  return response.data?.imageUrl || "";
}

export async function createJobRequest(payload) {
  
  const response = await apiClient.post("/api/jobs/create", {
    manualCategory: payload.category,
    problemDescription: payload.description,
    location: payload.location,
    city: payload.city,
    latitude: payload.latitude,
    longitude: payload.longitude,
    budgetAmount: Number(payload.budgetAmount),
  });

  return response.data;
}