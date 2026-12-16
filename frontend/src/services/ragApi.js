import apiClient from "../config/ApiClient";

export async function searchWorkers(query) {
  const response = await apiClient.get("/api/search/ask", {
    params: { query },
  });

  return response.data;
}