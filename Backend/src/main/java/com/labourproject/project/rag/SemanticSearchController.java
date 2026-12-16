package com.labourproject.project.rag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
public class SemanticSearchController {

        private static final int MAX_QUERY_LENGTH = 500;

    private final HybridSearchService hybridSearchService;
    private final RAGQueryService ragQueryService;
    public SemanticSearchController(
            HybridSearchService hybridSearchService,
            RAGQueryService ragQueryService) {
        this.hybridSearchService = hybridSearchService;
        this.ragQueryService = ragQueryService;
    }

    @GetMapping("/workers")
    public ResponseEntity<Map<String, Object>> searchWorkers(
            @RequestParam String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city) {

        if (!isValidQuery(query)) {
            return ResponseEntity.badRequest().body(
                    Map.of("error",
                            "Query must be at least 3 characters!"));
        }

        long start = System.currentTimeMillis();

        String normalizedQuery = query.trim();
        List<WorkerSearchResult> results = hybridSearchService.search(
                normalizedQuery, category, city);

        long latencyMs = System.currentTimeMillis() - start;

        return ResponseEntity.ok(Map.of(
                "query", normalizedQuery,
                "results", results,
                "count", results.size(),
                "latencyMs", latencyMs));
    }

    @GetMapping("/ask")
    public ResponseEntity<RAGResponse> askWorkerQuery(
            @RequestParam String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String city) {

        if (!isValidQuery(query)) {
            return ResponseEntity.badRequest().body(
                    RAGResponse.noMatch(
                            "Query too short!", 0));
        }

        RAGResponse response = ragQueryService
                .query(query.trim(), category, city);

        return ResponseEntity.ok(response);
    }

    private boolean isValidQuery(String query) {
        return query != null
                && !query.isBlank()
                && query.trim().length() >= 3
                && query.trim().length() <= MAX_QUERY_LENGTH;
    }
}