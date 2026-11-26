package com.priyankatech.migration.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import com.priyankatech.migration.scan.Finding;
import com.priyankatech.migration.scan.Finding.Severity;

/** Checks prompt assembly with a stub model, so it runs without an API key or network. */
class MigrationAssistantTest {

    static class StubChatModel implements ChatModel {
        Prompt lastPrompt;

        @Override
        public ChatResponse call(Prompt prompt) {
            lastPrompt = prompt;
            return new ChatResponse(List.of(new Generation(new AssistantMessage("## Summary\n- stub"))));
        }
    }

    private final StubChatModel model = new StubChatModel();
    private final KnowledgeBase knowledgeBase = mock(KnowledgeBase.class);
    private final MigrationAssistant assistant = new MigrationAssistant(ChatClient.create(model), knowledgeBase);

    @Test
    void migrationPromptCarriesSourceFindingsAndRules() {
        String source = "class Customer { java.util.Date createdAt = new java.util.Date(); }";
        Finding finding = new Finding("Customer.java", 1, "LEGACY_DATE", Severity.INFO, source,
                "Legacy date API", "Use java.time", false);

        String answer = assistant.suggestMigration("Customer.java", source, List.of(finding));

        assertThat(answer).startsWith("## Summary");
        verify(knowledgeBase).ensureLoaded();
        String sent = model.lastPrompt.getContents();
        assertThat(sent)
                .contains("Migrate this file: Customer.java")
                .contains("line 1 [LEGACY_DATE, INFO]")
                .contains(source)                       // braces in Java code survive templating
                .contains("Spring Boot 3");             // system rules are included
    }

    @Test
    void testGenerationPromptAsksForJUnit5() {
        assistant.generateTests("public class Calculator { int add(int a, int b) { return a + b; } }");

        assertThat(model.lastPrompt.getContents())
                .contains("JUnit 5")
                .contains("int add(int a, int b)");
    }

    @Test
    void issuesListExplainsWhenScannerFoundNothing() {
        assertThat(Prompts.issues(List.of())).contains("No rule-based findings");
    }
}
