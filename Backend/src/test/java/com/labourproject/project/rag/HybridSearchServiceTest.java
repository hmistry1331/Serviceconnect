package com.labourproject.project.rag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HybridSearchServiceTest {

    private VectorStore vectorStore;
    private JdbcTemplate jdbcTemplate;
    private HybridSearchService service;

    @BeforeEach
    void setUp() {
        vectorStore = mock(VectorStore.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        service = new HybridSearchService(vectorStore, jdbcTemplate);
    }

    @Test
    void returnsOneResultPerWorkerWhenMultipleChunksMatch() {
        Document profile = document("1", "worker_profile");
        Document review = document("1", "review");
        Document secondWorker = document("2", "worker_profile");

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of(profile, review, secondWorker));
        doReturn(List.of()).when(jdbcTemplate)
                .queryForList(anyString(), any(Object[].class));

        List<WorkerSearchResult> results = service.search(
                "plumbing leak", null, "Ahmedabad");

        assertEquals(2, results.size());
        assertEquals(1, results.get(0).getWorkerId());
        assertEquals(2, results.get(1).getWorkerId());
    }

    private Document document(String workerId, String type) {
        return new Document(
                type + " evidence",
                Map.of(
                        "worker_id", workerId,
                        "worker_name", "Worker " + workerId,
                        "category", "Plumbing",
                        "city", "Ahmedabad",
                        "experience", "5",
                        "type", type,
                        "is_verified", "true",
                        "is_available", "true"));
    }
}