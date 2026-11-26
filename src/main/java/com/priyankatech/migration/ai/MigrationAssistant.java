package com.priyankatech.migration.ai;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.priyankatech.migration.scan.Finding;

/** Uses the LLM, grounded in the knowledge base, to migrate a file and to write tests. */
@Service
public class MigrationAssistant {

    private final ChatClient chatClient;
    private final KnowledgeBase knowledgeBase;

    public MigrationAssistant(ChatClient chatClient, KnowledgeBase knowledgeBase) {
        this.chatClient = chatClient;
        this.knowledgeBase = knowledgeBase;
    }

    public String suggestMigration(String file, String source, List<Finding> findings) {
        knowledgeBase.ensureLoaded();
        return chatClient.prompt()
                .system(Prompts.MIGRATION_SYSTEM)
                .user(u -> u.text(Prompts.MIGRATION_USER)
                        .param("file", file)
                        .param("issues", Prompts.issues(findings))
                        .param("source", source))
                .call()
                .content();
    }

    public String generateTests(String source) {
        knowledgeBase.ensureLoaded();
        return chatClient.prompt()
                .system(Prompts.TESTS_SYSTEM)
                .user(u -> u.text(Prompts.TESTS_USER).param("source", source))
                .call()
                .content();
    }
}
