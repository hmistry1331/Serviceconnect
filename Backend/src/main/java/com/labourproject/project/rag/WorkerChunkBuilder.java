package com.labourproject.project.rag;

import com.labourproject.project.entity.Job_Requests;
import com.labourproject.project.entity.Review;
import com.labourproject.project.entity.Worker;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class WorkerChunkBuilder {

    public Document buildProfileChunk(Worker worker) {

                String name = valueOrDefault(worker.getUser().getName(), "Unknown worker");
                String category = valueOrDefault(worker.getTradeCategory(), "General services");
        int experience = worker.getExperienceYears();
        String city = worker.getHomeCity() != null
                ? worker.getHomeCity()
                : worker.getServiceArea();
                city = valueOrDefault(city, "Gujarat");

        String content = String.format(
                "%s is a %s professional with %d year%s of " +
                        "experience serving %s. " +
                        "Verified on ServiceConnect.",
                name,
                category,
                experience,
                experience == 1 ? "" : "s",
                city);

        Map<String, Object> metadata = Map.of(
                "type", "worker_profile",
                "worker_id", String.valueOf(worker.getId()),
                "worker_name", name,
                "category", category,
                "city", city,
                "experience", String.valueOf(experience),
                "rating_avg", "0.0",
                "rating_count", "0",
                "is_verified", String.valueOf(
                        "VERIFIED".equals(worker.getVerificationStatus())),
                "is_available", String.valueOf(worker.isAvailable()));
        return new Document(content, metadata);
    }

    public Document buildReviewChunk(
            Review review, Worker worker) {

        String category = valueOrDefault(worker.getTradeCategory(), "General services");
        String comment = review.getComment();
        int rating = review.getRating();
        String city = worker.getHomeCity() != null
                ? worker.getHomeCity()
                : worker.getServiceArea();
        city = valueOrDefault(city, "Gujarat");
        if (comment == null || comment.isBlank()) {
            return null;
        }
        String content = String.format(
                "Customer review for %s worker %s: %s " +
                        "Rating: %d out of 5 stars.",
                category,
                valueOrDefault(worker.getUser().getName(), "Unknown worker"),
                comment,
                rating);

        Map<String, Object> metadata = Map.of(
                "type", "review",
                "worker_id", String.valueOf(worker.getId()),
                "worker_name", valueOrDefault(worker.getUser().getName(), "Unknown worker"),
                "category", category,
                "city", city,
                "experience", String.valueOf(worker.getExperienceYears()),
                "rating", String.valueOf(rating),
                "is_verified", String.valueOf(
                        "VERIFIED".equals(worker.getVerificationStatus())),
                "is_available", String.valueOf(worker.isAvailable()));

        return new Document(content, metadata);
    }

    public Document buildJobChunk(
            Job_Requests job, Worker worker) {

        String description = job.getProblemDescription();

        if (description == null || description.isBlank()) {
            return null;
        }

        String jobCity = job.getCustomerCity() != null
                ? job.getCustomerCity()
                : job.getCustomerLocation();
        String workerCity = worker.getHomeCity() != null
                ? worker.getHomeCity()
                : worker.getServiceArea();
        String category = valueOrDefault(
                worker.getTradeCategory(), "General services");
        String workerName = valueOrDefault(
                worker.getUser().getName(), "Unknown worker");

        String content = String.format(
                "%s job completed by %s in %s: %s",
                category,
                workerName,
                valueOrDefault(jobCity, "Gujarat"),
                description);

        Map<String, Object> metadata = Map.of(
                "type", "completed_job",
                "worker_id", String.valueOf(worker.getId()),
                "worker_name", workerName,
                "category", category,
                "city", valueOrDefault(workerCity, "Gujarat"),
                "experience", String.valueOf(worker.getExperienceYears()),
                "is_verified", String.valueOf(
                        "VERIFIED".equals(worker.getVerificationStatus())),
                "is_available", String.valueOf(worker.isAvailable())
            );

        return new Document(content, metadata);
    }

    public List<Document> buildAllChunks(
            Worker worker,
            List<Review> reviews,
            List<Job_Requests> completedJobs) {

        List<Document> chunks = new ArrayList<>();

        chunks.add(buildProfileChunk(worker));

        for (Review review : reviews) {
            Document doc = buildReviewChunk(review, worker);
            if (doc != null)
                chunks.add(doc);
        }
        for (Job_Requests job : completedJobs) {
            Document doc = buildJobChunk(job, worker);
            if (doc != null)
                chunks.add(doc);
        }
        return chunks;
    }

        private String valueOrDefault(String value, String fallback) {
                return value == null || value.isBlank() ? fallback : value;
        }
}