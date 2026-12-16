package com.labourproject.project.service.impl;

import com.labourproject.project.dto.response.AIClassificationResponse;
import com.labourproject.project.service.AIService;

import org.slf4j.Logger;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class AIServiceImpl implements AIService {

    private ChatClient chatClient;

    private static final Logger logger = org.slf4j.LoggerFactory.getLogger(AIServiceImpl.class);
    public AIServiceImpl(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    private static final List<String> VALID_CATEGORIES = Arrays.asList(
            "Plumbing",
            "Electrical",
            "HVAC",
            "Carpentry",
            "Painting",
            "Cleaning",
            "Roofing");

    @Value("classpath:/prompts/system-message.st")
    private Resource systemMessage;

    @Value("classpath:/prompts/user-message.st")
    private Resource userMessage;

    @Override
    public AIClassificationResponse classifyProblem(
            String problemDescription) {

        try {

            String aiResponse = this.chatClient.prompt()
                    .system(system -> system.text(this.systemMessage))
                    .user(user -> user.text(this.userMessage).param("problemDescription", problemDescription))
                    .call()
                    .content();

            String cleanedCategory = cleanAIResponse(aiResponse);

            boolean isValid = isValidCategory(cleanedCategory);

            if (isValid) {
                return new AIClassificationResponse(
                        cleanedCategory,
                        true,
                        problemDescription,
                        "Category detected successfully!");
            } else {

                return new AIClassificationResponse(
                        cleanedCategory,
                        false,
                        problemDescription,
                        "AI could not confidently detect category. " +
                                "Please select manually!");
            }

        } catch (Exception e) {
            logger.error("Error during AI classification: ", e);
            return new AIClassificationResponse(
                    null,
                    false,
                    problemDescription,
                    "AI service unavailable. Please select category manually!");
        }
    }

    private String cleanAIResponse(String aiResponse) {
        if (aiResponse == null)
            return "";

        String cleaned = aiResponse
                .trim()
                .replaceAll("[^a-zA-Z]", "") // remove non-letters
                .toLowerCase();

        if (!cleaned.isEmpty()) {
            return cleaned.substring(0, 1).toUpperCase()
                    + cleaned.substring(1);
        }
        return cleaned;
    }

    private boolean isValidCategory(String category) {
        return VALID_CATEGORIES.stream()
                .anyMatch(valid -> valid.equalsIgnoreCase(category));
    }
}