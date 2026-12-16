package com.labourproject.project.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class QuoteNotificationService {

    private static final Logger logger = LoggerFactory.getLogger(QuoteNotificationService.class);

    private final RestClient restClient;
    private final boolean enabled;
    private final String webhookUrl;
    private final String webhookSecret;
    private final String frontendUrl;

    public QuoteNotificationService(
            RestClient.Builder restClientBuilder,
            @Value("${automation.quote-webhook.enabled:false}") boolean enabled,
            @Value("${automation.quote-webhook.url:}") String webhookUrl,
            @Value("${automation.quote-webhook.secret:}") String webhookSecret,
            @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.restClient = restClientBuilder.build();
        this.enabled = enabled;
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
        this.frontendUrl = frontendUrl;
    }

    @Async("notificationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendQuoteSubmittedNotification(QuoteSubmittedEvent event) {
        if (!enabled) {
            return;
        }

        if (webhookUrl == null || webhookUrl.isBlank()) {
            logger.warn("Quote webhook is enabled but no webhook URL is configured");
            return;
        }

        try {
            restClient.post()
                    .uri(webhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> {
                        if (webhookSecret != null && !webhookSecret.isBlank()) {
                            headers.set("X-ServiceConnect-Webhook-Secret", webhookSecret);
                        }
                    })
                    .body(Map.ofEntries(
                            Map.entry("event", "QUOTE_RECEIVED"),
                            Map.entry("quoteId", event.quoteId()),
                            Map.entry("jobId", event.jobId()),
                            Map.entry("customerName", event.customerName()),
                            Map.entry("customerEmail", event.customerEmail()),
                            Map.entry("customerPhone", event.customerPhone()),
                            Map.entry("workerName", event.workerName()),
                            Map.entry("quotedPrice", event.quotedPrice()),
                            Map.entry("category", event.category()),
                            Map.entry("city", event.city()),
                            Map.entry("jobUrl", buildJobUrl(event.jobId()))))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception exception) {
            logger.error("Quote webhook delivery failed for quoteId={}", event.quoteId(), exception);
        }
    }

    private String buildJobUrl(int jobId) {
        return frontendUrl.replaceAll("/+$", "") + "/job/" + jobId;
    }
}