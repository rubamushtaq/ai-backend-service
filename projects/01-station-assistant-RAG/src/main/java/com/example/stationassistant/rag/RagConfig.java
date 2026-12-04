package com.example.stationassistant.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiEmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Builds the RAG pipeline. Three steps, in order:
 * 1. Indexing (at startup): split the document, turn each piece into an
 *    embedding (a list of numbers that represents its meaning), and store it.
 * 2. Retrieval (per question): embed the question and find the closest pieces.
 * 3. Augmentation (per question): add those pieces to the question for Gemini.
 */
@Configuration
public class RagConfig {

    @Bean
    EmbeddingModel embeddingModel(@Value("${gemini.api-key}") String apiKey) {
        return GoogleGenAiEmbeddingModel.builder()
                .apiKey(apiKey)
                .modelName("gemini-embedding-001")
                .build();
    }

    /** In memory: the data is lost when the app stops. A real system uses a database such as PostgreSQL with pgvector. */
    @Bean
    EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    PolicyAssistant policyAssistant(ChatModel chatModel,
                                    EmbeddingModel embeddingModel,
                                    EmbeddingStore<TextSegment> embeddingStore) throws IOException {
        // Step 1: indexing. Split into pieces of about 300 tokens with 30 tokens of overlap.
        String text = new ClassPathResource("policies/station-procedures.txt")
                .getContentAsString(StandardCharsets.UTF_8);

        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(300, 30))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();
        ingestor.ingest(Document.from(text));

        // Step 2: retrieval. Return the 3 pieces closest in meaning to the question.
        ContentRetriever retriever = EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(3)
                .build();

        // Step 3: augmentation. The assistant adds the retrieved pieces to each question.
        return AiServices.builder(PolicyAssistant.class)
                .chatModel(chatModel)
                .contentRetriever(retriever)
                .build();
    }
}
