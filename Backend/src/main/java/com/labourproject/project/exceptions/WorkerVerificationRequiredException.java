package com.labourproject.project.exceptions;

import org.springframework.security.access.AccessDeniedException;

public class WorkerVerificationRequiredException extends AccessDeniedException {

    public WorkerVerificationRequiredException(String message) {
        super(message);
    }
}
