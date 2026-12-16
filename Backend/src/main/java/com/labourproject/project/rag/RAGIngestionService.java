package com.labourproject.project.rag;

import com.labourproject.project.repositories.JobRequestRepository;
import com.labourproject.project.repositories.ReviewRepository;
import com.labourproject.project.repositories.WorkerRepository;
import com.labourproject.project.entity.Job_Requests;
import com.labourproject.project.entity.Review;
import com.labourproject.project.entity.Worker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RAGIngestionService {

    private static final Logger log =
            LoggerFactory.getLogger(RAGIngestionService.class);

    private final VectorStore vectorStore;
    private final WorkerRepository workerRepository;
    private final ReviewRepository reviewRepository;
    private final JobRequestRepository jobRequestRepository;
    private final WorkerChunkBuilder chunkBuilder;
    private final JdbcTemplate jdbcTemplate;

    public RAGIngestionService(
            VectorStore vectorStore,
            WorkerRepository workerRepository,
            ReviewRepository reviewRepository,
            JobRequestRepository jobRequestRepository,
            WorkerChunkBuilder chunkBuilder,
            JdbcTemplate jdbcTemplate) {
        this.vectorStore = vectorStore;
        this.workerRepository = workerRepository;
        this.reviewRepository = reviewRepository;
        this.jobRequestRepository = jobRequestRepository;
        this.chunkBuilder = chunkBuilder;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void indexAllWorkers() {
        List<Worker> allWorkers = workerRepository.findAll();
        log.info("Starting full index of {} workers...",
                allWorkers.size());

        int success = 0;
        int failed = 0;

        for (Worker worker : allWorkers) {
            try {
                indexWorker(worker.getId());
                success++;
            } catch (Exception e) {
                log.error("Failed to index worker {}: {}",
                        worker.getId(), e.getMessage());
                failed++;
            }
        }

        log.info("Indexing complete! Success: {}, Failed: {}",
                success, failed);
    }

    public void indexWorker(int workerId) {

        deleteWorkerChunks(workerId);

        Worker worker = workerRepository
                .findById(workerId)
                .orElse(null);

        if (worker == null) {
            log.warn("Worker {} not found for indexing!", workerId);
            return;
        }

        if (!"VERIFIED".equals(worker.getVerificationStatus())
                || !worker.isAvailable()) {
            log.info("Skipping worker {} because it is not verified and available",
                    workerId);
            return;
        }

        List<Review> reviews = reviewRepository
                .findReviewsByWorkerId(workerId);

        List<Job_Requests> completedJobs = jobRequestRepository
                .findByWorkerIdAndStatus(workerId, "COMPLETED");

        List<Document> chunks = chunkBuilder.buildAllChunks(
                worker, reviews, completedJobs);

        if (!chunks.isEmpty()) {
            vectorStore.add(chunks);
            log.info("Indexed {} chunks for worker {} ({})",
                    chunks.size(),
                    workerId,
                    worker.getUser().getName());
        }
    }

    private void deleteWorkerChunks(int workerId) {
        try {
            int deleted = jdbcTemplate.update(
                "DELETE FROM vector_store " +
                    "WHERE metadata->>'worker_id' = ?",
                String.valueOf(workerId));
            log.info("Deleted {} old chunks for worker {}",
                deleted, workerId);
        } catch (Exception e) {
            throw new IllegalStateException(
                "Could not delete old chunks for worker " + workerId,
                e);
        }
    }

    public String getIndexStats() {
        try {
            SearchRequest request = SearchRequest
                .builder()
                .query("worker professional")
                .topK(1000)
                .build();

            List<Document> all =
                vectorStore.similaritySearch(request);

            long profileCount = all.stream()
                    .filter(d -> "worker_profile"
                        .equals(d.getMetadata().get("type")))
                    .count();
            long reviewCount = all.stream()
                    .filter(d -> "review"
                        .equals(d.getMetadata().get("type")))
                    .count();
            long jobCount = all.stream()
                    .filter(d -> "completed_job"
                        .equals(d.getMetadata().get("type")))
                    .count();

            return String.format(
                "Total chunks: %d | Profiles: %d | " +
                "Reviews: %d | Jobs: %d",
                all.size(), profileCount,
                reviewCount, jobCount
            );
        } catch (Exception e) {
            return "Stats unavailable: " + e.getMessage();
        }
    }
}