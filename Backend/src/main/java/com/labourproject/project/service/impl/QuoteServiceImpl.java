package com.labourproject.project.service.impl;

import com.labourproject.project.repositories.*;
import com.labourproject.project.dto.request.QuoteRequest;
import com.labourproject.project.dto.response.QuoteResponse;
import com.labourproject.project.entity.*;
import com.labourproject.project.exceptions.ResourceNotFoundException;
import com.labourproject.project.exceptions.WorkerVerificationRequiredException;
import com.labourproject.project.service.QuoteService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class QuoteServiceImpl implements QuoteService {

    private QuoteRepository quoteRepository;
    private JobRequestRepository jobRequestRepository;
    private WorkerRepository workerRepository;
    private UserRepository userRepository;
        private ApplicationEventPublisher eventPublisher;


    public QuoteServiceImpl(QuoteRepository quoteRepository, JobRequestRepository jobRequestRepository,
                WorkerRepository workerRepository, UserRepository userRepository,
                ApplicationEventPublisher eventPublisher) {
        this.quoteRepository = quoteRepository;
        this.jobRequestRepository = jobRequestRepository;
        this.workerRepository = workerRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
}

    @Override
    @Transactional
    public QuoteResponse submitQuote(int jobRequestId,
                                     QuoteRequest request,
                                     String workerEmail) {


        Job_Requests jobRequest = jobRequestRepository
                .findByIdForUpdate(jobRequestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Job not found!"));


        String currentStatus = jobRequest.getStatus();
        if (!JobStatus.OPEN.equals(currentStatus)
                && !JobStatus.QUOTES_AVAILABLE.equals(currentStatus)
                && !JobStatus.LEGACY_PENDING.equals(currentStatus)) {
            throw new ResourceNotFoundException(
                    "Quotes can only be submitted while the job is open!"
            );
        }


        User user = userRepository.findByEmail(workerEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found!"));

        Worker worker = workerRepository.findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Worker profile not found!"));

        if (!"VERIFIED".equals(worker.getVerificationStatus())) {
            throw new WorkerVerificationRequiredException(
                    "Only verified workers can submit quotes!");
        }


        if (quoteRepository.findByJobRequestIdAndWorkerId(jobRequestId, worker.getId()).isPresent()) {
            throw new ResourceNotFoundException(
                    "You have already submitted a quote for this job!"
            );
        }
        Quote quote = new Quote();
        quote.setJobRequest(jobRequest);
        quote.setWorker(worker);
        quote.setQuotedPrice(request.getQuotedPrice());
        quote.setMessage(request.getMessage());
        quote.setStatus("PENDING");
        quote.setCreatedAt(LocalDateTime.now());
        quote.setUpdatedAt(LocalDateTime.now());
        quoteRepository.save(quote);


        jobRequest.setStatus(JobStatus.QUOTES_AVAILABLE);
        jobRequest.setUpdatedAt(LocalDateTime.now());
        jobRequestRepository.save(jobRequest);

        eventPublisher.publishEvent(new QuoteSubmittedEvent(
                quote.getId(),
                jobRequest.getId(),
                jobRequest.getCustomer().getName(),
                jobRequest.getCustomer().getEmail(),
                jobRequest.getCustomer().getPhone(),
                worker.getUser().getName(),
                quote.getQuotedPrice(),
                jobRequest.getCategory(),
                jobRequest.getCustomerCity()));

        return mapToResponse(quote);
    }

    @Override
    @Transactional
    public QuoteResponse selectQuote(int quoteId,
                                     String customerEmail) {

        Quote quote = quoteRepository.findByIdForUpdate(quoteId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Quote not found!"));


        validateCustomerOwnsJob(
                quote.getJobRequest(), customerEmail
        );

        Job_Requests lockedJob = jobRequestRepository
                .findByIdForUpdate(quote.getJobRequest().getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Job not found!"));

        if (!"PENDING".equals(quote.getStatus())
                || (!JobStatus.OPEN.equals(lockedJob.getStatus())
                && !JobStatus.QUOTES_AVAILABLE.equals(lockedJob.getStatus())
                && !JobStatus.LEGACY_PENDING.equals(lockedJob.getStatus())
                && !JobStatus.LEGACY_QUOTE_RECEIVED.equals(lockedJob.getStatus()))) {
            throw new ResourceNotFoundException(
                    "This quote is no longer available for selection!"
            );
        }

        quote.setStatus("ACCEPTED");
        quote.setUpdatedAt(LocalDateTime.now());
        quoteRepository.save(quote);

        Job_Requests jobRequest = lockedJob;
        jobRequest.setWorker(quote.getWorker());
        jobRequest.setStatus(JobStatus.ASSIGNED);
        jobRequest.setUpdatedAt(LocalDateTime.now());
        jobRequestRepository.save(jobRequest);

        quoteRepository.findByJobRequestId(jobRequest.getId()).stream()
                .filter(other -> other.getId() != quote.getId())
                .filter(other -> "PENDING".equals(other.getStatus()))
                .forEach(other -> {
                    other.setStatus("DECLINED");
                    other.setUpdatedAt(LocalDateTime.now());
                    quoteRepository.save(other);
                });

        return mapToResponse(quote);
    }


    @Override
    @Transactional(readOnly = true)
    public List<QuoteResponse> getQuotesForJob(int jobRequestId,
                                               String customerEmail) {

        Job_Requests jobRequest = jobRequestRepository
                .findById(jobRequestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Job not found!"));

        validateCustomerOwnsJob(jobRequest, customerEmail);

        return quoteRepository
                .findByJobRequestId(jobRequestId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void validateCustomerOwnsJob(Job_Requests jobRequest,
                                         String customerEmail) {
        if (!jobRequest.getCustomer()
                .getEmail()
                .equals(customerEmail)) {
            throw new ResourceNotFoundException(
                    "You do not have access to this job!"
            );
        }
    }

    private QuoteResponse mapToResponse(Quote quote) {
        return new QuoteResponse(
                quote.getId(),
                quote.getJobRequest().getId(),
                quote.getWorker().getUser().getName(),
                quote.getWorker().getTradeCategory(),
                quote.getQuotedPrice(),
                quote.getMessage(),
                quote.getStatus(),
                quote.getCreatedAt()
        );
    }
}
