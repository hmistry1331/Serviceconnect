package com.labourproject.project.service.impl;

import com.labourproject.project.repositories.*;
import com.labourproject.project.dto.response.*;
import com.labourproject.project.entity.*;
import com.labourproject.project.exceptions.ResourceNotFoundException;
import com.labourproject.project.service.CustomerDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CustomerDashboardServiceImpl
        implements CustomerDashboardService {

    private UserRepository userRepository;
    private JobRequestRepository jobRequestRepository;
    private QuoteRepository quoteRepository;
    private ReviewRepository reviewRepository;


    public CustomerDashboardServiceImpl(UserRepository userRepository, JobRequestRepository jobRequestRepository,
                QuoteRepository quoteRepository, ReviewRepository reviewRepository) {
        this.userRepository = userRepository;
        this.jobRequestRepository = jobRequestRepository;
        this.quoteRepository = quoteRepository;
        this.reviewRepository = reviewRepository;
}


    @Override
    public CustomerDashboardResponse getSummary(
            String customerEmail) {


        User customer = userRepository
                .findByEmail(customerEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found!"));


        List<Job_Requests> allJobs = jobRequestRepository
                .findByCustomer(customer);
        Map<Integer, Double> acceptedQuotePrices = getAcceptedQuotePrices(allJobs);


        List<String> activeStatuses = Arrays.asList(
                "OPEN", "PENDING", "QUOTES_AVAILABLE",
                "ASSIGNED", "IN_PROGRESS"
        );


        int totalJobs = allJobs.size();

        int activeJobs = (int) allJobs.stream()
                .filter(j -> activeStatuses
                        .contains(j.getStatus()))
                .count();

        int completedJobs = (int) allJobs.stream()
                .filter(j -> "COMPLETED"
                        .equals(j.getStatus()))
                .count();

        int cancelledJobs = (int) allJobs.stream()
                .filter(j -> "CANCELLED"
                        .equals(j.getStatus()))
                .count();



        double totalSpent = allJobs.stream()
                .filter(j -> "COMPLETED"
                        .equals(j.getStatus()))
                .mapToDouble(j -> acceptedQuotePrices.getOrDefault(
                        j.getId(), j.getBudgetAmount()))
                .sum();


        CustomerDashboardResponse response =
                new CustomerDashboardResponse();
        response.setCustomerName(customer.getName());
        response.setEmail(customer.getEmail());
        response.setProfileImageUrl(customer.getProfileImageUrl());
        response.setTotalJobsPosted(totalJobs);
        response.setActiveJobs(activeJobs);
        response.setCompletedJobs(completedJobs);
        response.setCancelledJobs(cancelledJobs);
        response.setTotalAmountSpent(
                Math.round(totalSpent * 100.0) / 100.0
        );

        return response;
    }


    @Override
    public List<JobRequestResponse> getAllMyJobs(
            String customerEmail) {

        User customer = userRepository
                .findByEmail(customerEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found!"));

        List<Job_Requests> jobs = jobRequestRepository.findByCustomer(customer)
                .stream()
                .sorted((a, b) -> b.getCreatedAt()
                        .compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
        Map<Integer, Double> acceptedQuotePrices = getAcceptedQuotePrices(jobs);

        return jobs.stream()
                .map(job -> mapToJobResponse(job, acceptedQuotePrices))
                .collect(Collectors.toList());
    }


    @Override
    public List<JobRequestResponse> getCompletedJobs(
            String customerEmail) {

        User customer = userRepository
                .findByEmail(customerEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found!"));

        List<Job_Requests> jobs = jobRequestRepository.findByCustomer(customer)
                .stream()
                .filter(j -> "COMPLETED"
                        .equals(j.getStatus()))
                .sorted((a, b) -> b.getCreatedAt()
                        .compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
        Map<Integer, Double> acceptedQuotePrices = getAcceptedQuotePrices(jobs);

        return jobs.stream()
                .map(job -> mapToJobResponse(job, acceptedQuotePrices))
                .collect(Collectors.toList());
    }


    @Override
    public List<ReviewResponse> getMyReviews(
            String customerEmail) {

        User customer = userRepository
                .findByEmail(customerEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found!"));

        return reviewRepository
                .findReviewsByCustomerId(customer.getId())
                .stream()
                .map(this::mapToReviewResponse)
                .collect(Collectors.toList());
    }


    private Map<Integer, Double> getAcceptedQuotePrices(
            List<Job_Requests> jobs) {
        if (jobs.isEmpty()) {
            return Map.of();
        }

        return quoteRepository.findByJobRequestIdInAndStatus(
                        jobs.stream().map(Job_Requests::getId).toList(),
                        "ACCEPTED")
                .stream()
                .collect(Collectors.toMap(
                        quote -> quote.getJobRequest().getId(),
                        Quote::getQuotedPrice));
    }

    private JobRequestResponse mapToJobResponse(
            Job_Requests job, Map<Integer, Double> acceptedQuotePrices) {
        String workerName = job.getWorker() != null
                ? job.getWorker().getUser().getName()
                : null;
        return new JobRequestResponse(
                job.getId(),
                job.getCustomer().getName(),
                job.getCategory(),
                job.getProblemDescription(),
                job.getCustomerLocation(),
                job.getCustomerCity(),
                job.getCustomerLatitude(),
                job.getCustomerLongitude(),
                job.getBudgetAmount(),
                job.getStatus(),
                workerName,
                job.getBeforeImageUrl(),
                job.getAfterImageUrl(),
                acceptedQuotePrices.get(job.getId()),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }

    private ReviewResponse mapToReviewResponse(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getJobRequest().getId(),
                review.getCustomer().getName(),
                review.getWorker().getUser().getName(),
                review.getWorker().getTradeCategory(),
                review.getRating(),
                review.getComment(),
                review.getCreatedAt()
        );
    }
}