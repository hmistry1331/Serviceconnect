package com.labourproject.project;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class RAGSmokeTest {

    @Autowired
    private VectorStore vectorStore;

    @Test
    void testVectorStoreWorking() {
        // Step 1 — Create test document!
        Document doc = new Document(
            "Ramesh Shah is an Electrical professional " +
            "with 5 years of experience serving Ahmedabad.",
            Map.of(
                "worker_id", "99",
                "worker_name", "Ramesh Shah",
                "category", "Electrical",
                "city",      "Ahmedabad"
            )
        );
        List<Document> docs= List.of(doc);
        // Step 2 — Store in Neon pgvector!
        vectorStore.add(docs);
        System.out.println("✅ Document stored in pgvector!");

        // Step 3 — Search using Spring AI 2.0.1 API!
        SearchRequest request = SearchRequest
                .builder()
                .query("electrician Ahmedabad")
                .topK(3)
                .build();

        List<Document> results =
                vectorStore.similaritySearch(request);

        // Step 4 — Verify result found!
        assertFalse(results.isEmpty(),
            "Should find at least one result!");

        System.out.println("✅ Search working!");
        System.out.println(
            "Found: " + results.get(0).getText()
        );

        // Step 5 — Cleanup test data!
        vectorStore.delete(List.of(doc.getId()));
        System.out.println("✅ Cleanup done!");
    }
}