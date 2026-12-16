import apiClient from "../config/ApiClient"; 


export async function submitQuote(jobId, quotedPrice, draft) {
  const response = await apiClient.post(`/api/quotes/submit/${jobId}`, {
    quotedPrice: quotedPrice,
    message: typeof draft === "string" ? draft : draft.message || "",
  });

  return response.data;
}

export async function getWorkerJobs() {
    const response = await apiClient.get("/api/jobs/worker/feed");
    return response.data;
}