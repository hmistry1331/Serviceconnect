package com.labourproject.project.service.impl;

public record QuoteSubmittedEvent(
        int quoteId,
        int jobId,
        String customerName,
        String customerEmail,
        String customerPhone,
        String workerName,
        double quotedPrice,
        String category,
        String city) {
}