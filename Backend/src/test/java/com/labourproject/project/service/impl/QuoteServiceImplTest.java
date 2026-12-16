package com.labourproject.project.service.impl;

import com.labourproject.project.dto.request.QuoteRequest;
import com.labourproject.project.entity.Job_Requests;
import com.labourproject.project.entity.Quote;
import com.labourproject.project.entity.User;
import com.labourproject.project.entity.Worker;
import com.labourproject.project.repositories.JobRequestRepository;
import com.labourproject.project.repositories.QuoteRepository;
import com.labourproject.project.repositories.UserRepository;
import com.labourproject.project.repositories.WorkerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuoteServiceImplTest {

    @Mock
    private QuoteRepository quoteRepository;

    @Mock
    private JobRequestRepository jobRequestRepository;

    @Mock
    private WorkerRepository workerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private QuoteServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new QuoteServiceImpl(
                quoteRepository,
                jobRequestRepository,
                workerRepository,
                userRepository,
                eventPublisher);
    }

    @Test
    void publishesQuoteReceivedEventWithSmsPayloadData() {
        User customer = new User();
        customer.setName("Amit");
        customer.setEmail("amit@example.com");
        customer.setPhone("9876543210");

        User workerUser = new User();
        workerUser.setName("Ramesh");

        Worker worker = new Worker();
        worker.setId(7);
        worker.setUser(workerUser);
        worker.setTradeCategory("Plumbing");
        worker.setVerificationStatus("VERIFIED");

        Job_Requests jobRequest = new Job_Requests();
        jobRequest.setId(123);
        jobRequest.setCustomer(customer);
        jobRequest.setWorker(worker);
        jobRequest.setStatus("OPEN");
        jobRequest.setCategory("Plumbing");
        jobRequest.setCustomerCity("Ahmedabad");

        when(jobRequestRepository.findByIdForUpdate(123)).thenReturn(Optional.of(jobRequest));
        when(userRepository.findByEmail("ramesh@example.com")).thenReturn(Optional.of(workerUser));
        when(workerRepository.findByUserId(any(Integer.class))).thenReturn(Optional.of(worker));
        when(quoteRepository.findByJobRequestIdAndWorkerId(123, 7))
                .thenReturn(Optional.empty());
        when(quoteRepository.save(any())).thenAnswer(invocation -> {
            Quote quote = invocation.getArgument(0);
            quote.setId(456);
            return quote;
        });

        QuoteRequest request = new QuoteRequest();
        request.setQuotedPrice(1500);
        request.setMessage("I can repair the leaking pipe.");

        service.submitQuote(123, request, "ramesh@example.com");

        ArgumentCaptor<QuoteSubmittedEvent> eventCaptor =
                ArgumentCaptor.forClass(QuoteSubmittedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());

        QuoteSubmittedEvent event = eventCaptor.getValue();
        assertEquals(456, event.quoteId());
        assertEquals(123, event.jobId());
        assertEquals("Amit", event.customerName());
        assertEquals("amit@example.com", event.customerEmail());
        assertEquals("9876543210", event.customerPhone());
        assertEquals("Ramesh", event.workerName());
        assertEquals(1500, event.quotedPrice());
        assertEquals("Plumbing", event.category());
        assertEquals("Ahmedabad", event.city());
    }

    @Test
    void selectingQuoteAssignsWorkerAndDeclinesOtherQuotes() {
        User customer = new User();
        customer.setEmail("amit@example.com");
        customer.setName("Amit");

        User workerUser = new User();
        workerUser.setName("Ramesh");

        Worker worker = new Worker();
        worker.setId(7);
        worker.setUser(workerUser);
        worker.setTradeCategory("Plumbing");
        worker.setVerificationStatus("VERIFIED");

        Job_Requests jobRequest = new Job_Requests();
        jobRequest.setId(123);
        jobRequest.setCustomer(customer);
        jobRequest.setStatus("QUOTES_AVAILABLE");

        Quote selected = new Quote();
        selected.setId(456);
        selected.setJobRequest(jobRequest);
        selected.setWorker(worker);
        selected.setStatus("PENDING");
        selected.setQuotedPrice(1500);
        selected.setMessage("I can repair the leaking pipe.");

        Quote other = new Quote();
        other.setId(457);
        other.setJobRequest(jobRequest);
        other.setWorker(worker);
        other.setStatus("PENDING");

        when(quoteRepository.findByIdForUpdate(456)).thenReturn(Optional.of(selected));
        when(jobRequestRepository.findByIdForUpdate(123)).thenReturn(Optional.of(jobRequest));
        when(quoteRepository.findByJobRequestId(123)).thenReturn(List.of(selected, other));

        service.selectQuote(456, "amit@example.com");

        assertEquals("ASSIGNED", jobRequest.getStatus());
        assertEquals(worker, jobRequest.getWorker());
        assertEquals("ACCEPTED", selected.getStatus());
        assertEquals("DECLINED", other.getStatus());
        verify(jobRequestRepository).save(jobRequest);
    }
}