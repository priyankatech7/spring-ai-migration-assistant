package com.priyankatech.migration.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.priyankatech.migration.fix.JakartaImportFixer;
import com.priyankatech.migration.scan.MigrationScanner;
import com.priyankatech.migration.scan.Rules;

@Configuration
public class AiConfig {

    /** In-memory vector store; swap for PGvector or Redis in production. */
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    /** Chat client that retrieves the most relevant migration guidance for every request (RAG). */
    @Bean
    ChatClient chatClient(ChatClient.Builder builder, VectorStore vectorStore) {
        return builder
                .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore)
                        .searchRequest(SearchRequest.builder().topK(4).similarityThreshold(0.4).build())
                        .build())
                .build();
    }

    @Bean
    MigrationScanner migrationScanner() {
        return new MigrationScanner(Rules.defaults());
    }

    @Bean
    JakartaImportFixer jakartaImportFixer() {
        return new JakartaImportFixer();
    }
}
