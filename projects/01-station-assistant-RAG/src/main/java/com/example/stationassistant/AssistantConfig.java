package com.example.stationassistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.service.AiServices;

/**
 * Wires the provider and the agent together at startup.
 * To switch providers, change only the chatModel bean and the matching
 * dependency in pom.xml. StationAssistant and StationTools stay the same.
 */
@Configuration
public class AssistantConfig {

    @Bean
    ChatModel chatModel(@Value("${gemini.api-key}") String apiKey,
                        @Value("${gemini.model}") String modelName) {
        return GoogleGenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .build();
    }

    @Bean
    StationAssistant stationAssistant(ChatModel chatModel, StationTools tools) {
        return AiServices.builder(StationAssistant.class)
                .chatModel(chatModel)
                .tools(tools)
                .build();
    }
}
