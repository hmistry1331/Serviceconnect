package com.labourproject.project.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
// import org.springframework.ai.chat.prompt.ChatOptions.Builder;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration  
public class AiConfig {


    @Bean  
    public ChatClient chatClient(ChatClient.Builder builder) {  
        
        return builder
        .defaultAdvisors(new SimpleLoggerAdvisor())
//        .defaultSystem("You are a helpful assistant that classifies problems into categories")
        .defaultOptions(OpenAiChatOptions.builder()
                .model("openai/gpt-oss-120b")
                .temperature(0.5))
        .build();
    }  
}
