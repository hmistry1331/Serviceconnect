package com.labourproject.project.service.impl;

import com.labourproject.project.entity.Job_Requests;
import com.labourproject.project.entity.User;
import com.labourproject.project.entity.Worker;
import com.labourproject.project.repositories.JobRequestRepository;
import com.labourproject.project.repositories.UserRepository;
import com.labourproject.project.repositories.WorkerRepository;
import com.labourproject.project.service.AIService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobRequestServiceImplTest {

    @Mock
    private JobRequestRepository jobRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkerRepository workerRepository;

    @Mock
    private AIService aiService;

    private JobRequestServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new JobRequestServiceImpl(
                jobRequestRepository,
                userRepository,
                workerRepository,
                aiService);
    }

    @Test
    void refusesToCompleteJobWithoutAfterPhoto() {
        Job_Requests job = setUpAssignedInProgressJob(null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateStatus(123, "COMPLETED", "worker@example.com"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(
                "Upload an after photo before marking this job as completed.",
                exception.getReason());
        verify(jobRequestRepository, never()).save(any(Job_Requests.class));
        assertEquals("IN_PROGRESS", job.getStatus());
    }

    @Test
    void completesJobAfterAfterPhotoHasBeenUploaded() {
        setUpAssignedInProgressJob("https://images.example.com/after.jpg");
        when(jobRequestRepository.save(any(Job_Requests.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.updateStatus(
                123,
                "COMPLETED",
                "worker@example.com");

        assertEquals("COMPLETED", response.getStatus());
        assertEquals("https://images.example.com/after.jpg", response.getAfterImageUrl());
    }

    private Job_Requests setUpAssignedInProgressJob(String afterImageUrl) {
        User workerUser = new User();
        workerUser.setId(9);
        workerUser.setName("Worker");
        workerUser.setEmail("worker@example.com");

        User customer = new User();
        customer.setName("Customer");

        Worker worker = new Worker();
        worker.setId(7);
        worker.setUser(workerUser);

        Job_Requests job = new Job_Requests();
        job.setId(123);
        job.setCustomer(customer);
        job.setWorker(worker);
        job.setStatus("IN_PROGRESS");
        job.setAfterImageUrl(afterImageUrl);

        when(jobRequestRepository.findById(123)).thenReturn(Optional.of(job));
        when(userRepository.findByEmail("worker@example.com"))
                .thenReturn(Optional.of(workerUser));
        when(workerRepository.findByUserId(9)).thenReturn(Optional.of(worker));

        return job;
    }
}
