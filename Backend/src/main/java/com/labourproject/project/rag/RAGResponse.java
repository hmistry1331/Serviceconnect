package com.labourproject.project.rag;

import java.util.List;

public class RAGResponse {

    
    private String status;      // "success" / "no_match" / "fallback"
    private String answer;              // LLM response!
    private List<WorkerSearchResult> workers; // Raw results!
    private long latencyMs;
    private int workerCount;

    private RAGResponse() {}

    // ── Factory methods ───────────────────────────────────

    public static RAGResponse success(
            List<WorkerSearchResult> workers,
            String answer,
            long latencyMs) {
        RAGResponse r = new RAGResponse();
        r.status = "success";
        r.answer = answer;
        r.workers = workers;
        r.latencyMs = latencyMs;
        r.workerCount = workers.size();
        return r;
    }

    public static RAGResponse noMatch(
            String reason,
            long latencyMs) {
        RAGResponse r = new RAGResponse();
        r.status = "no_match";
        r.answer = reason;
        r.workers = List.of();
        r.latencyMs = latencyMs;
        r.workerCount = 0;
        return r;
    }

    public static RAGResponse fallback(
            List<WorkerSearchResult> workers,
            String message,
            long latencyMs) {
        RAGResponse r = new RAGResponse();
        r.status = "fallback";
        r.answer = message;
        r.workers = workers;
        r.latencyMs = latencyMs;
        r.workerCount = workers.size();
        return r;
    }

    // ── Getters ───────────────────────────────────────────

    public String getStatus() { return status; }
    public String getAnswer() { return answer; }
    public List<WorkerSearchResult> getWorkers() {
        return workers;
    }
    public long getLatencyMs() { return latencyMs; }
    public int getWorkerCount() { return workerCount; }
}