package com.labourproject.project.service.impl;

import com.labourproject.project.entity.Job_Requests;
import com.labourproject.project.entity.Quote;
import com.labourproject.project.entity.User;
import com.labourproject.project.entity.Worker;
import com.labourproject.project.repositories.JobRequestRepository;
import com.labourproject.project.repositories.QuoteRepository;
import com.labourproject.project.repositories.ReviewRepository;
import com.labourproject.project.repositories.UserRepository;
import com.labourproject.project.repositories.WorkerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkerDashboardServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkerRepository workerRepository;

    @Mock
    private JobRequestRepository jobRequestRepository;

    @Mock
    private QuoteRepository quoteRepository;

    @Mock
    private ReviewRepository reviewRepository;

    private WorkerDashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WorkerDashboardServiceImpl(
                userRepository,
                workerRepository,
                jobRequestRepository,
                quoteRepository,
                reviewRepository);
    }

    @Test
    void returnsAcceptedQuoteAsAgreedAmountWithoutReplacingCustomerBudget() {
        User workerUser = new User();
        workerUser.setId(7);
        workerUser.setEmail("worker@example.com");
        workerUser.setName("Worker");

        User customer = new User();
        customer.setName("Customer");

        Worker worker = new Worker();
        worker.setId(3);
        worker.setUser(workerUser);

        Job_Requests job = new Job_Requests();
        job.setId(42);
        job.setWorker(worker);
        job.setCustomer(customer);
        job.setBudgetAmount(1000);
        job.setStatus("COMPLETED");
        job.setCreatedAt(LocalDateTime.now());

        Quote acceptedQuote = new Quote();
        acceptedQuote.setJobRequest(job);
        acceptedQuote.setQuotedPrice(1250);
        acceptedQuote.setStatus("ACCEPTED");

        when(userRepository.findByEmail("worker@example.com"))
                .thenReturn(Optional.of(workerUser));
        when(workerRepository.findByUserId(7)).thenReturn(Optional.of(worker));
        when(jobRequestRepository.findByWorker(worker)).thenReturn(List.of(job));
        when(quoteRepository.findByJobRequestIdInAndStatus(
                List.of(42), "ACCEPTED"))
                .thenReturn(List.of(acceptedQuote));

        var jobs = service.getAllAssignedJobs("worker@example.com");

        assertEquals(1, jobs.size());
        assertEquals(1000, jobs.get(0).getBudgetAmount());
        assertEquals(1250, jobs.get(0).getAgreedAmount());
    }
}
