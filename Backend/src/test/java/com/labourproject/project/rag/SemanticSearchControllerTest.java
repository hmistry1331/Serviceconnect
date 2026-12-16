package com.labourproject.project.rag;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SemanticSearchControllerTest {

    private HybridSearchService hybridSearchService;
    private RAGQueryService ragQueryService;
    private SemanticSearchController controller;

    @BeforeEach
    void setUp() {
        hybridSearchService = mock(HybridSearchService.class);
        ragQueryService = mock(RAGQueryService.class);
        controller = new SemanticSearchController(
                hybridSearchService, ragQueryService);
    }

    @Test
    void trimsSearchQueryBeforePassingItToHybridSearch() {
        when(hybridSearchService.search(anyString(), isNull(), isNull()))
            .thenReturn(List.of());

        controller.searchWorkers("  plumber leak  ", null, null);

        verify(hybridSearchService)
                .search("plumber leak", null, null);
    }

    @Test
    void rejectsWhitespaceOnlyAndOversizedQueries() {
        ResponseEntity<Map<String, Object>> blank =
                controller.searchWorkers("  a ", null, null);
        ResponseEntity<RAGResponse> oversized = controller.askWorkerQuery(
                "x".repeat(501), null, null);

        assertEquals(400, blank.getStatusCode().value());
        assertEquals(400, oversized.getStatusCode().value());
        verifyNoInteractions(hybridSearchService, ragQueryService);
    }
}