package com.labourproject.project.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RAGMetricsService {

    private static final Logger log =
            LoggerFactory.getLogger(RAGMetricsService.class);

    private final HybridSearchService hybridSearchService;
    private final RAGQueryService ragQueryService;

    public RAGMetricsService(
            HybridSearchService hybridSearchService,
            RAGQueryService ragQueryService) {
        this.hybridSearchService = hybridSearchService;
        this.ragQueryService = ragQueryService;
    }

    // ─────────────────────────────────────────────────────
    // Metric 1 — Precision@K
    // Of top K retrieved workers, what fraction
    // are actually relevant?
    // ─────────────────────────────────────────────────────
    public double computePrecisionAtK(
            List<WorkerSearchResult> retrieved,
            List<Integer> relevantIds,
            int k) {

        if (relevantIds.isEmpty() || k <= 0) {
            // For queries with no workers yet →
            // not included in precision calc!
            return -1;
        }

        List<WorkerSearchResult> topK =
                retrieved.stream()
                         .limit(k)
                         .toList();

        if (topK.isEmpty()) {
            return -1;
        }

        long relevant = topK.stream()
                .filter(r -> relevantIds
                    .contains(r.getWorkerId()))
                .count();

        return (double) relevant / Math.min(k, topK.size());
    }

    private double computeCategoryPrecisionAtK(
            List<WorkerSearchResult> retrieved,
            String category,
            int k) {

        if (k <= 0) {
            return -1;
        }

        List<WorkerSearchResult> topK = retrieved.stream()
                .limit(k)
                .toList();

        if (topK.isEmpty()) {
            return -1;
        }

        long relevant = topK.stream()
                .filter(result -> category.equalsIgnoreCase(
                        result.getCategory()))
                .count();

        return (double) relevant / topK.size();
    }

    // ─────────────────────────────────────────────────────
    // Metric 2 — End-to-end latency measurement
    // Runs query N times and computes p50/p95/p99!
    // ─────────────────────────────────────────────────────
    public LatencyStats measureLatency(
            String query,
            int runs) {

        if (runs <= 0) {
            throw new IllegalArgumentException("runs must be greater than zero");
        }

        List<Long> latencies = new ArrayList<>();

        // Warm-up run — first run is slow due to
        // ONNX model loading + JIT compilation!
        ragQueryService.query(query, null, null);

        // Timed runs!
        for (int i = 0; i < runs; i++) {
            long start = System.currentTimeMillis();
            ragQueryService.query(query, null, null);
            latencies.add(System.currentTimeMillis() - start);
        }

        Collections.sort(latencies);

        return new LatencyStats(
            latencies.get(0),
            latencies.get(percentileIndex(latencies.size(), 0.50)),
            latencies.get(percentileIndex(latencies.size(), 0.95)),
            latencies.get(latencies.size() - 1),
            (long) latencies.stream()
                    .mapToLong(Long::longValue)
                    .average()
                    .orElse(0)
        );
    }

    public LatencyStats measureRetrievalLatency(
            String query,
            int runs) {

        if (runs <= 0) {
            throw new IllegalArgumentException("runs must be greater than zero");
        }

        List<Long> latencies = new ArrayList<>();
        hybridSearchService.search(query, null, null);

        for (int i = 0; i < runs; i++) {
            long start = System.currentTimeMillis();
            hybridSearchService.search(query, null, null);
            latencies.add(System.currentTimeMillis() - start);
        }

        Collections.sort(latencies);

        return new LatencyStats(
                latencies.get(0),
                latencies.get(percentileIndex(latencies.size(), 0.50)),
                latencies.get(percentileIndex(latencies.size(), 0.95)),
                latencies.get(latencies.size() - 1),
                (long) latencies.stream()
                        .mapToLong(Long::longValue)
                        .average()
                        .orElse(0));
    }

    private int percentileIndex(int sampleSize, double percentile) {
        return Math.min(sampleSize - 1,
                (int) Math.ceil(sampleSize * percentile) - 1);
    }

    // ─────────────────────────────────────────────────────
    // Metric 3 — Out-of-scope abstention rate
    // Does system correctly say "no match"
    // for unrelated queries?
    // ─────────────────────────────────────────────────────
    public double computeAbstentionRate(
            List<String> outOfScopeQueries) {

        int correct = 0;

        for (String query : outOfScopeQueries) {
            try {
                RAGResponse response =
                        ragQueryService.query(
                            query, null, null);

                // Correct abstention = no_match
                // OR zero workers returned!
                boolean abstained =
                    "no_match".equals(response.getStatus())
                    || response.getWorkerCount() == 0;

                if (abstained) correct++;

                log.info(
                    "Out-of-scope '{}' → status={} " +
                    "workers={} → {}",
                    query,
                    response.getStatus(),
                    response.getWorkerCount(),
                    abstained ? "✅ ABSTAINED" : "❌ HALLUCINATED"
                );
            } catch (Exception e) {
                log.error("Error on query '{}': {}",
                        query, e.getMessage());
            }
        }

        return (double) correct / outOfScopeQueries.size();
    }

    // ─────────────────────────────────────────────────────
    // Full metrics run — call this once!
    // ─────────────────────────────────────────────────────
    public MetricsReport runFullMetrics() {
        log.info("Starting RAG metrics evaluation...");
        MetricsReport report = new MetricsReport();

        // ── Metric 1: Precision@5 ─────────────────────
        log.info("Computing Precision@5...");
        List<Double> precisions = new ArrayList<>();

        Map<String, String> categoryQueries = new LinkedHashMap<>();
        categoryQueries.put("Electrical",
            "reliable electrician house wiring Ahmedabad");
        categoryQueries.put("Plumbing",
            "fix kitchen sink pipe leaking water");
        categoryQueries.put("HVAC",
            "AC not cooling properly service repair");
        categoryQueries.put("Carpentry",
            "custom wooden bookshelf built carpenter");
        categoryQueries.put("Painting",
            "house interior painting 2BHK flat walls");
        categoryQueries.put("Roofing",
            "roof leaking monsoon waterproofing terrace");

        for (Map.Entry<String, String> test : categoryQueries.entrySet()) {
            List<WorkerSearchResult> results = hybridSearchService.search(
                    test.getValue(), null, null);
            double precision = computeCategoryPrecisionAtK(
                results, test.getKey(), 5);
            if (precision >= 0) {
            precisions.add(precision);
            }
                log.info("{} Precision@5: {} | top5={}",
                    test.getKey(), precision,
                    results.stream()
                        .limit(5)
                        .map(result -> result.getWorkerId() + ":"
                            + result.getCategory())
                        .toList());
        }

        double avgPrecision = precisions.isEmpty() ? 0
                : precisions.stream()
                    .mapToDouble(Double::doubleValue)
                    .average().orElse(0);

        report.setPrecisionAtFive(avgPrecision);
        log.info("Average Precision@5: {}",
                String.format("%.2f%%",
                    avgPrecision * 100));

        // ── Metric 2: Latency ─────────────────────────
        log.info("Measuring retrieval latency (10 runs)...");
        LatencyStats latency = measureRetrievalLatency(
            "reliable electrician Ahmedabad", 10);
        report.setLatencyStats(latency);
        log.info("Latency: p50={}ms p95={}ms",
                latency.p50(), latency.p95());

        // ── Metric 3: Abstention rate ─────────────────
        log.info("Measuring out-of-scope abstention...");
        List<String> outOfScope = List.of(
            "find me a dentist in Ahmedabad",
            "book a taxi to airport",
            "order food delivery biryani",
            "software developer for mobile app",
            "tuition teacher for maths class 10"
        );
        double abstentionRate =
                computeAbstentionRate(outOfScope);
        report.setAbstentionRate(abstentionRate);
        log.info("Abstention rate: {}%",
                String.format("%.0f", abstentionRate * 100));

        // ── Metric 4: Index stats ─────────────────────
        String stats =
                hybridSearchService.getIndexStats();
        report.setIndexStats(stats);
        log.info("Index: {}", stats);

        log.info("Metrics evaluation complete!");
        return report;
    }

    // ─────────────────────────────────────────────────────
    // Supporting records and classes
    // ─────────────────────────────────────────────────────

    public record LatencyStats(
        long min,
        long p50,
        long p95,
        long max,
        long avg
    ) {}

    public static class MetricsReport {
        private double precisionAtFive;
        private LatencyStats latencyStats;
        private double abstentionRate;
        private String indexStats;

        public double getPrecisionAtFive() {
            return precisionAtFive;
        }
        public void setPrecisionAtFive(double v) {
            this.precisionAtFive = v;
        }
        public LatencyStats getLatencyStats() {
            return latencyStats;
        }
        public void setLatencyStats(LatencyStats v) {
            this.latencyStats = v;
        }
        public double getAbstentionRate() {
            return abstentionRate;
        }
        public void setAbstentionRate(double v) {
            this.abstentionRate = v;
        }
        public String getIndexStats() {
            return indexStats;
        }
        public void setIndexStats(String v) {
            this.indexStats = v;
        }
    }
}