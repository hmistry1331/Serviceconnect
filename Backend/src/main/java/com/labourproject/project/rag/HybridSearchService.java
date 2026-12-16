package com.labourproject.project.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class HybridSearchService {

        private static final Logger log = LoggerFactory.getLogger(HybridSearchService.class);

        // RRF constant — 60 is the standard value!
        // Reduces influence of very high ranks!
        private static final int RRF_K = 60;

        // Similarity threshold — below this = not relevant!
        private static final double MIN_SIMILARITY = 0.30;

        // How many results to fetch from each source!
        private static final int TOP_K = 5;

        private final VectorStore vectorStore;
        private final JdbcTemplate jdbcTemplate;

        public HybridSearchService(
                        VectorStore vectorStore,
                        JdbcTemplate jdbcTemplate) {
                this.vectorStore = vectorStore;
                this.jdbcTemplate = jdbcTemplate;
        }

        // ─────────────────────────────────────────────────────
        // MAIN METHOD — Hybrid Search with RRF!
        // ─────────────────────────────────────────────────────
        public List<WorkerSearchResult> search(
                        String query,
                        String categoryFilter, // optional
                        String cityFilter) { // optional

                long startTime = System.currentTimeMillis();

                // Step 1 — Run vector search!
                List<Document> vectorResults = runVectorSearch(
                                query, categoryFilter, cityFilter);

                // Step 2 — Run keyword search (PostgreSQL FTS)!
                List<Map<String, Object>> keywordResults = runKeywordSearch(query, categoryFilter, cityFilter);

                // Step 3 — Combine with RRF!
                Map<String, Double> rrfScores = computeRRF(
                                vectorResults, keywordResults);

                // Step 4 — Build final result list!
                List<WorkerSearchResult> results = buildResults(
                                rrfScores, vectorResults, keywordResults);

                long elapsed = System.currentTimeMillis() - startTime;
                log.info("Hybrid search for '{}' → {} results in {}ms",
                                query, results.size(), elapsed);

                return results;
        }

        // ─────────────────────────────────────────────────────
        // STEP 1 — Vector Search via pgvector!
        // ─────────────────────────────────────────────────────
        private List<Document> runVectorSearch(
                        String query,
                        String categoryFilter,
                        String cityFilter) {

                try {
                        SearchRequest.Builder builder = SearchRequest
                                        .builder()
                                        .query(query)
                                        .topK(TOP_K)
                                        .similarityThreshold(MIN_SIMILARITY);

                        FilterExpressionBuilder filterBuilder = new FilterExpressionBuilder();
                        FilterExpressionBuilder.Op metadataFilter = null;

                        if (categoryFilter != null && !categoryFilter.isBlank()) {
                                metadataFilter = filterBuilder.eq(
                                                "category", categoryFilter.trim());
                        }
                        if (cityFilter != null && !cityFilter.isBlank()) {
                                FilterExpressionBuilder.Op cityExpression = filterBuilder.eq("city", cityFilter.trim());
                                metadataFilter = metadataFilter == null
                                                ? cityExpression
                                                : filterBuilder.and(metadataFilter, cityExpression);
                        }
                        FilterExpressionBuilder.Op eligibilityFilter = filterBuilder.and(
                                        filterBuilder.eq("is_verified", "true"),
                                        filterBuilder.eq("is_available", "true"));
                        metadataFilter = metadataFilter == null
                                        ? eligibilityFilter
                                        : filterBuilder.and(metadataFilter, eligibilityFilter);
                        builder.filterExpression(metadataFilter.build());

                        List<Document> results = vectorStore.similaritySearch(builder.build());

                        log.debug("Vector search returned {} docs",
                                        results.size());
                        return results;

                } catch (Exception e) {
                        log.error("Vector search failed: {}", e.getMessage());
                        throw new ResponseStatusException(
                                        HttpStatus.SERVICE_UNAVAILABLE,
                                        "Vector search is temporarily unavailable",
                                        e);
                }
        }

        // ─────────────────────────────────────────────────────
        // STEP 2 — PostgreSQL Full Text Search (BM25-like)!
        // ─────────────────────────────────────────────────────
        private List<Map<String, Object>> runKeywordSearch(
                        String query,
                        String categoryFilter,
                        String cityFilter) {

                try {
                        // Convert query to PostgreSQL tsquery format!
                        // "plumber bathroom leak" →
                        // "plumber & bathroom & leak"
                        String tsQuery = Arrays
                                        .stream(query.trim().split("\\s+"))
                                        .filter(w -> w.length() > 2)
                                        .map(w -> w.replaceAll(
                                                        "[^a-zA-Z0-9]", ""))
                                        .filter(w -> !w.isBlank())
                                        .collect(Collectors.joining(" | "));

                        if (tsQuery.isBlank()) {
                                return List.of();
                        }

                        // Build SQL with optional filters!
                        StringBuilder sql = new StringBuilder();
                        List<Object> params = new ArrayList<>();

                        sql.append("""
                                        SELECT
                                            metadata->>'worker_id'    AS worker_id,
                                            metadata->>'worker_name'  AS worker_name,
                                            metadata->>'category'     AS category,
                                            metadata->>'city'         AS city,
                                            metadata->>'experience'  AS experience,
                                            metadata->>'type'         AS chunk_type,
                                            content,
                                            ts_rank(
                                                to_tsvector('english', content),
                                                to_tsquery('english', ?)
                                            ) AS keyword_score
                                        FROM vector_store
                                        WHERE
                                                                    metadata->>'is_verified' = 'true'
                                                                    AND metadata->>'is_available' = 'true'
                                                                    AND
                                            to_tsvector('english', content)
                                            @@ to_tsquery('english', ?)
                                        """);

                        params.add(tsQuery);
                        params.add(tsQuery);

                        // Optional category filter!
                        if (categoryFilter != null
                                        && !categoryFilter.isBlank()) {
                                sql.append(
                                                " AND metadata->>'category' = ?");
                                params.add(categoryFilter);
                        }

                        // Optional city filter!
                        if (cityFilter != null
                                        && !cityFilter.isBlank()) {
                                sql.append(
                                                " AND metadata->>'city' ILIKE ? ");
                                params.add("%" + cityFilter + "%");
                        }

                        sql.append("ORDER BY keyword_score DESC ");
                        sql.append(" LIMIT ? ");
                        params.add(TOP_K);

                        List<Map<String, Object>> results = jdbcTemplate.queryForList(
                                        sql.toString(),
                                        params.toArray());

                        log.debug("Keyword search returned {} docs",
                                        results.size());
                        return results;

                } catch (Exception e) {
                        log.error("Keyword search failed: {}",
                                        e.getMessage());
                        throw new ResponseStatusException(
                                        HttpStatus.SERVICE_UNAVAILABLE,
                                        "Keyword search is temporarily unavailable",
                                        e);
                }
        }

        // ─────────────────────────────────────────────────────
        // STEP 3 — Reciprocal Rank Fusion (RRF)!
        // ─────────────────────────────────────────────────────
        // Combines vector and keyword results by RANK
        // not by raw score — more robust!
        //
        // RRF score = 1/(K + rank_in_vector_results)
        // + 1/(K + rank_in_keyword_results)
        // ─────────────────────────────────────────────────────
        private Map<String, Double> computeRRF(
                        List<Document> vectorResults,
                        List<Map<String, Object>> keywordResults) {

                Map<String, Double> scores = new HashMap<>();

                Set<String> seenVectorWorkers = new HashSet<>();
                for (int i = 0; i < vectorResults.size(); i++) {
                        Document doc = vectorResults.get(i);
                        String workerId = String.valueOf(
                                        doc.getMetadata().get("worker_id"));

                        if (!"null".equals(workerId)
                                        && seenVectorWorkers.add(workerId)) {
                                double contribution = 1.0 / (RRF_K + i + 1);
                                scores.merge(workerId, contribution,
                                                Double::sum);
                        }
                }

                Set<String> seenKeywordWorkers = new HashSet<>();
                for (int i = 0; i < keywordResults.size(); i++) {
                        Map<String, Object> row = keywordResults.get(i);
                        String workerId = String.valueOf(row.get("worker_id"));

                        if (!"null".equals(workerId)
                                        && seenKeywordWorkers.add(workerId)) {
                                double contribution = 1.0 / (RRF_K + i + 1);
                                scores.merge(workerId, contribution,
                                                Double::sum);
                        }
                }

                // Sort by RRF score descending!
                return scores.entrySet().stream()
                                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                                .collect(Collectors.toMap(
                                                Map.Entry::getKey,
                                                Map.Entry::getValue,
                                                (e1, e2) -> e1,
                                                LinkedHashMap::new));
        }

        // ─────────────────────────────────────────────────────
        // STEP 4 — Build final WorkerSearchResult list!
        // ─────────────────────────────────────────────────────
        private List<WorkerSearchResult> buildResults(
                        Map<String, Double> rrfScores,
                        List<Document> vectorResults,
                        List<Map<String, Object>> keywordResults) {

                // Index vector results by worker_id for fast lookup!
                Map<String, List<Document>> vectorByWorker = vectorResults.stream()
                                .filter(d -> d.getMetadata()
                                                .get("worker_id") != null)
                                .collect(Collectors.groupingBy(
                                                d -> (String) d.getMetadata()
                                                                .get("worker_id")));

                // Index keyword results by worker_id!
                Map<String, List<Map<String, Object>>> keywordByWorker = keywordResults.stream()
                                .filter(r -> r.get("worker_id") != null)
                                .collect(Collectors.groupingBy(
                                                r -> (String) r.get("worker_id")));

                List<WorkerSearchResult> results = new ArrayList<>();

                for (Map.Entry<String, Double> entry : rrfScores.entrySet()) {

                        String workerId = entry.getKey();
                        double rrfScore = entry.getValue();

                        WorkerSearchResult result = new WorkerSearchResult();
                        try {
                                result.setWorkerId(Integer.parseInt(workerId));
                        } catch (NumberFormatException e) {
                                log.warn(
                                                "Skipping malformed worker id in vector metadata: {}",
                                                workerId);
                                continue;
                        }
                        result.setFinalScore(rrfScore);

                        // Fill metadata from vector results!
                        List<Document> workerDocs = vectorByWorker.getOrDefault(
                                        workerId, List.of());

                        // Find profile chunk first!
                        Optional<Document> metaChunk = workerDocs
                                        .stream()
                                        .filter(d -> "worker_profile".equals(
                                                        d.getMetadata().get("type")))
                                        .findFirst();
                        if (metaChunk.isEmpty()) {
                                metaChunk = workerDocs.stream()
                                                .filter(d -> d.getMetadata()
                                                                .get("worker_name") != null)
                                                .findFirst();
                        }

                        // If not in vector results, check keyword results!
                        if (metaChunk.isEmpty() && keywordByWorker
                                        .containsKey(workerId)) {
                                Map<String, Object> keywordRow = keywordByWorker.get(workerId).get(0);
                                result.setWorkerName(
                                                (String) keywordRow.get("worker_name"));
                                result.setCategory(
                                                (String) keywordRow.get("category"));
                                result.setCity(
                                                (String) keywordRow.get("city"));
                                result.setExperience(
                                                keywordRow.get("experience") + " years");
                        } else if (metaChunk.isPresent()) {
                                Map<String, Object> meta = metaChunk.get().getMetadata();
                                result.setWorkerName(
                                                (String) meta.get("worker_name"));
                                result.setCategory(
                                                (String) meta.get("category"));
                                result.setCity(
                                                (String) meta.get("city"));
                                result.setExperience(
                                                meta.get("experience") + " years");
                        }

                        workerDocs.stream()
                                        .map(Document::getScore)
                                        .filter(Objects::nonNull)
                                        .max(Double::compareTo)
                                        .ifPresent(result::setVectorScore);

                        for (int i = 0; i < keywordResults.size(); i++) {
                                if (workerId.equals(String.valueOf(
                                                keywordResults.get(i).get("worker_id")))) {
                                        result.setKeywordRank(i + 1);
                                        break;
                                }
                        }

                        // Collect review evidence!
                        List<String> reviews = workerDocs.stream()
                                        .filter(d -> "review".equals(
                                                        d.getMetadata().get("type")))
                                        .map(Document::getText)
                                        .limit(3)
                                        .toList();
                        result.setMatchedReviews(reviews);

                        List<String> jobs = workerDocs.stream()
                                        .filter(d -> "completed_job".equals(
                                                        d.getMetadata().get("type")))
                                        .map(Document::getText)
                                        .limit(2)
                                        .toList();
                        result.setMatchedJobs(jobs);

                        // Build match reason!
                        boolean inVector = !workerDocs.isEmpty();
                        boolean inKeyword = keywordByWorker
                                        .containsKey(workerId);

                        if (inVector && inKeyword) {
                                result.setMatchReason(
                                                "Matched by both semantic " +
                                                                "and keyword search");
                        } else if (inVector) {
                                result.setMatchReason(
                                                "Matched by semantic similarity");
                        } else {
                                result.setMatchReason(
                                                "Matched by keyword search");
                        }

                        results.add(result);
                }

                return results;
        }

        public String getIndexStats() {
                try {
                        List<Map<String, Object>> stats = jdbcTemplate.queryForList("""
                                            SELECT
                                                metadata->>'type' AS chunk_type,
                                                COUNT(*) AS count
                                            FROM vector_store
                                            GROUP BY metadata->>'type'
                                            ORDER BY count DESC
                                        """);

                        return stats.stream()
                                        .map(r -> r.get("chunk_type")
                                                        + ": " + r.get("count"))
                                        .collect(Collectors.joining(" | "));
                } catch (Exception e) {
                        return "Stats unavailable: " + e.getMessage();
                }
        }
}