package com.labourproject.project.rag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rag/admin")
public class RAGIngestionController {

    private final RAGIngestionService ingestionService;
    private final RAGMetricsService metricsService;

    public RAGIngestionController(
            RAGIngestionService ingestionService,
            RAGMetricsService metricsService) {
        this.ingestionService = ingestionService;
        this.metricsService = metricsService;
    }

    @PostMapping("/index-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> indexAll() {
        ingestionService.indexAllWorkers();
        return ResponseEntity.ok(Map.of(
                "message", "Full indexing complete!"));
    }

    @PostMapping("/index-worker/{workerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> indexWorker(
            @PathVariable int workerId) {
        ingestionService.indexWorker(workerId);
        return ResponseEntity.ok(Map.of(
                "message",
                "Worker " + workerId + " indexed!"));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> stats() {
        return ResponseEntity.ok(Map.of(
                "stats", ingestionService.getIndexStats()));
    }

    @GetMapping("/metrics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> runMetrics() {

        RAGMetricsService.MetricsReport report = metricsService.runFullMetrics();

        RAGMetricsService.LatencyStats lat = report.getLatencyStats();

        return ResponseEntity.ok(Map.of(
                "precisionAt5",
                String.format("%.1f%%",
                        report.getPrecisionAtFive() * 100),
                "abstentionRate",
                String.format("%.0f%%",
                        report.getAbstentionRate() * 100),
                "latency", Map.of(
                        "p50ms", lat.p50(),
                        "p95ms", lat.p95(),
                        "avgMs", lat.avg()),
                "indexStats", report.getIndexStats()));
    }
}