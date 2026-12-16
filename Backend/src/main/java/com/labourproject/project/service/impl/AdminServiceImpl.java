package com.labourproject.project.service.impl;

import com.labourproject.project.repositories.*;
import com.labourproject.project.dto.response.*;
import com.labourproject.project.entity.*;
import com.labourproject.project.service.AdminService;
import com.labourproject.project.rag.RAGIngestionService;
import org.slf4j.Logger;
import jakarta.transaction.Transactional;

import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    private UserRepository userRepository;
    private WorkerRepository workerRepository;
    private RAGIngestionService ragIngestionService;
    private JobRequestRepository jobRequestRepository;
    private QuoteRepository quoteRepository;
    private static final Logger log = org.slf4j.LoggerFactory.getLogger(AdminServiceImpl.class);
        public AdminServiceImpl(UserRepository userRepository,
                        WorkerRepository workerRepository,
                        JobRequestRepository jobRequestRepository,
                        QuoteRepository quoteRepository,
                        RAGIngestionService ragIngestionService) {
                this.userRepository = userRepository;
                this.workerRepository = workerRepository;
                this.jobRequestRepository = jobRequestRepository;
                this.quoteRepository = quoteRepository;
                this.ragIngestionService = ragIngestionService;
        }

    @Override
    public List<AdminWorkerResponse> getPendingWorkers() {
        return workerRepository
                .findByVerificationStatus("PENDING")
                .stream()
                .map(this::mapToWorkerResponse)
                .collect(Collectors.toList());
    }

    @Override
    public AdminWorkerResponse verifyWorker(int workerId) {

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new RuntimeException("Worker not found!"));

        if (!"PENDING".equals(worker.getVerificationStatus())) {
            throw new RuntimeException(
                    "Worker is already " +
                            worker.getVerificationStatus() + "!");
        }

        worker.setVerificationStatus("VERIFIED");
        worker.setAvailable(true);
        workerRepository.save(worker);

          try {
        ragIngestionService.indexWorker(workerId);
        } catch (Exception e) {
                log.warn("RAG indexing failed after verification: {}",
                        e.getMessage());
        }    
        return mapToWorkerResponse(worker);
    }

    @Override
    public AdminWorkerResponse rejectWorker(int workerId,
            String reason) {

        Worker worker = workerRepository.findById(workerId)
                .orElseThrow(() -> new RuntimeException("Worker not found!"));

        if (!"PENDING".equals(worker.getVerificationStatus())) {
            throw new RuntimeException(
                    "Worker is already " +
                            worker.getVerificationStatus() + "!");
        }

        worker.setVerificationStatus("REJECTED");
        worker.setAvailable(false);
        worker.setRejectionReason(reason);
        workerRepository.save(worker);

        return mapToWorkerResponse(worker);
    }

    @Override
    public List<AdminUserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    @Override
    public AdminUserResponse suspendUser(int userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if (user.isSuspended()) {
            throw new RuntimeException(
                    "User is already suspended!");
        }

        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException(
                    "Cannot suspend an admin account!");
        }

        user.setSuspended(true);
        userRepository.save(user);

        return mapToUserResponse(user);
    }

    @Override
    public AdminUserResponse unsuspendUser(int userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if (!user.isSuspended()) {
            throw new RuntimeException(
                    "User is not suspended!");
        }

        user.setSuspended(false);
        userRepository.save(user);

        return mapToUserResponse(user);
    }

    @Override
    @Transactional
    public void deleteUser(int userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found!"));

        if ("ADMIN".equals(user.getRole())) {
            throw new RuntimeException(
                    "Cannot delete an admin account!");
        }
        if ("WORKER".equals(user.getRole())) {
            workerRepository.findByUserId(userId)
                    .ifPresent(workerRepository::delete);
        }
        userRepository.delete(user);
    }

    @Override
    public List<JobRequestResponse> getAllJobRequests() {
        List<Job_Requests> jobs = jobRequestRepository.findAll();
        Map<Integer, Double> acceptedQuotePrices = getAcceptedQuotePrices(jobs);

        return jobs
                .stream()
                .map(job -> mapToJobResponse(job, acceptedQuotePrices))
                .collect(Collectors.toList());
    }

    @Override
    public PlatformStatsResponse getPlatformStats() {

        PlatformStatsResponse stats = new PlatformStatsResponse();

        stats.setTotalUsers(userRepository.count());
        stats.setTotalWorkers(
                userRepository.findByRole("WORKER").size());
        stats.setTotalCustomers(
                userRepository.findByRole("CUSTOMER").size());
        stats.setSuspendedUsers(
                userRepository.findByIsSuspended(true).size());

        stats.setTotalJobRequests(
                jobRequestRepository.count());
        stats.setPendingJobs(
                jobRequestRepository.findByStatus("PENDING").size());
        stats.setCompletedJobs(
                jobRequestRepository.findByStatus("COMPLETED").size());
        stats.setCancelledJobs(
                jobRequestRepository.findByStatus("CANCELLED").size());
        stats.setPendingWorkerVerifications(
                workerRepository
                        .findByVerificationStatus("PENDING").size());
        stats.setVerifiedWorkers(
                workerRepository
                        .findByVerificationStatus("VERIFIED").size());

        return stats;
    }

    private AdminWorkerResponse mapToWorkerResponse(Worker worker) {
        return new AdminWorkerResponse(
                worker.getId(),
                worker.getUser().getId(),
                worker.getUser().getName(),
                worker.getUser().getEmail(),
                worker.getTradeCategory(),
                worker.getServiceArea(),
                worker.getExperienceYears(),
                worker.getVerificationStatus(),
                worker.isAvailable(),
                worker.getRejectionReason());
    }

    private AdminUserResponse mapToUserResponse(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                user.isSuspended(),
                user.getCreatedAt());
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
            Job_Requests jobRequest, Map<Integer, Double> acceptedQuotePrices) {
        String workerName = jobRequest.getWorker() != null
                ? jobRequest.getWorker().getUser().getName()
                : null;
        return new JobRequestResponse(
                jobRequest.getId(),
                jobRequest.getCustomer().getName(),
                jobRequest.getCategory(),
                jobRequest.getProblemDescription(),
                jobRequest.getCustomerLocation(),
                jobRequest.getCustomerCity(),
                jobRequest.getCustomerLatitude(),
                jobRequest.getCustomerLongitude(),
                jobRequest.getBudgetAmount(),
                jobRequest.getStatus(),
                workerName,
                jobRequest.getBeforeImageUrl(),
                jobRequest.getAfterImageUrl(),
                acceptedQuotePrices.get(jobRequest.getId()),
                jobRequest.getCreatedAt(),
                jobRequest.getUpdatedAt());
    }
}