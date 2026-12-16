package com.labourproject.project.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import org.springframework.core.io.Resource;

import java.util.List;

@Service
public class RAGQueryService {

    private static final Logger log = LoggerFactory.getLogger(RAGQueryService.class);

    private final HybridSearchService hybridSearchService;
    private final ChatClient chatClient;

    @Value("classpath:/prompts/rag-system.st")
    private Resource ragSystemMessage;

    @Value("classpath:/prompts/rag-user.st")
    private Resource ragUserMessage;

    public RAGQueryService(
            HybridSearchService hybridSearchService,
            ChatClient chatClient) {
        this.hybridSearchService = hybridSearchService;
        this.chatClient = chatClient;
    }

    // ── Main method — full RAG pipeline! ─────────────────
    public RAGResponse query(
            String userQuery,
            String categoryFilter,
            String cityFilter) {

        long start = System.currentTimeMillis();

        // Step 1 — Retrieve relevant chunks!
        List<WorkerSearchResult> searchResults = hybridSearchService.search(
                userQuery,
                categoryFilter,
                cityFilter);

        // Step 2 — Check if anything relevant found!
        if (searchResults.isEmpty()) {
            return RAGResponse.noMatch(
                    "No verified workers found matching " +
                            "your query. Please try different keywords " +
                            "or check back later as new workers join!",
                    System.currentTimeMillis() - start);
        }

        // Step 3 — Build context from retrieved chunks!
        String context = buildContext(searchResults);

        // Step 4 — Call Groq LLM!
        String llmResponse;
        try {
            llmResponse = chatClient
                    .prompt()
                    .system(system -> system.text(ragSystemMessage))
                    .user(user -> user.text(ragUserMessage)
                    .param("context", context)
                    .param("query", userQuery))
                    .call()
                    .content();
                        if (llmResponse == null || llmResponse.isBlank()) {
                                throw new IllegalStateException("LLM returned an empty response");
                        }
        } catch (Exception e) {
            log.error("Groq LLM call failed: {}",
                    e.getMessage());
            // Graceful fallback — return search results
            // without LLM summary!
            return RAGResponse.fallback(
                    searchResults,
                    "AI summary unavailable. " +
                            "Here are the matched workers!",
                    System.currentTimeMillis() - start);
        }

        long latency = System.currentTimeMillis() - start;
        log.info("RAG query completed in {}ms | " +
                "Results: {} | Score: {}",
                latency, searchResults.size(), searchResults.get(0).getFinalScore());

        return RAGResponse.success(
                searchResults,
                llmResponse,
                latency);
    }

    // ── Build context string from search results ──────────
    private String buildContext(
            List<WorkerSearchResult> results) {

        StringBuilder ctx = new StringBuilder();

        for (int i = 0; i < results.size(); i++) {
            WorkerSearchResult r = results.get(i);

            ctx.append("--- WORKER ").append(i + 1)
                    .append(" ---\n");
            ctx.append("Name: ").append(
                    r.getWorkerName()).append("\n");
            ctx.append("Category: ").append(
                    r.getCategory()).append("\n");
            ctx.append("City: ").append(
                    r.getCity()).append("\n");
            ctx.append("Experience: ").append(
                    r.getExperience()).append("\n");

            // Add review evidence!
            if (!r.getMatchedReviews().isEmpty()) {
                ctx.append("Customer Reviews:\n");
                r.getMatchedReviews().forEach(review -> ctx.append("  - ").append(review)
                        .append("\n"));
            }

            // Add job evidence!
            if (!r.getMatchedJobs().isEmpty()) {
                ctx.append("Past Jobs:\n");
                r.getMatchedJobs().forEach(job -> ctx.append("  - ").append(job)
                        .append("\n"));
            }

            ctx.append("\n");
        }

        return ctx.toString();
    }
}