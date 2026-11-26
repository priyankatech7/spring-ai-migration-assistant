package com.priyankatech.migration.ai;

import java.util.List;
import java.util.stream.Collectors;

import com.priyankatech.migration.scan.Finding;

/**
 * Prompt text kept in one place so it can be reviewed and unit-tested. Source code is always
 * passed as a template parameter, never concatenated into the template, so braces in Java code
 * cannot break template rendering.
 */
public final class Prompts {

    public static final String MIGRATION_SYSTEM = """
            You are a senior Java engineer migrating enterprise code from Java 8 / Spring Boot 2
            to Java 21 / Spring Boot 3 / Spring Security 6.
            Rules:
            - Keep behaviour identical. Do not invent new features or change public APIs unless the migration requires it.
            - Use the migration guidance provided in the context. If the context does not cover something, say so.
            - Prefer modern Java where it makes the code clearer: records, var for obvious local types,
              switch expressions, pattern matching for instanceof, java.time instead of Date.
            - Use constructor injection.
            Answer in Markdown with exactly these sections:
            ## Summary  (2-4 bullets: what changes and why)
            ## Migrated code  (the full updated file in one java code block)
            ## Risks to check  (bullets: anything a reviewer or tester must verify)
            """;

    public static final String MIGRATION_USER = """
            Migrate this file: {file}

            Issues found by the static scanner:
            {issues}

            Source:
            {source}
            """;

    public static final String TESTS_SYSTEM = """
            You are a senior Java engineer writing unit tests for Spring Boot 3 code.
            Rules:
            - JUnit 5 (org.junit.jupiter) and Mockito (MockitoExtension), AssertJ assertions.
            - Test behaviour, not implementation details. Cover the happy path, edge cases and error paths.
            - One clear Arrange / Act / Assert block per test, descriptive method names.
            - Do not start a Spring context unless the class cannot be tested without one.
            - Return only the complete test class in one java code block, then a short bullet list of the cases covered.
            """;

    public static final String TESTS_USER = """
            Write unit tests for this class:

            {source}
            """;

    private Prompts() {
    }

    /** Formats scanner findings as a bullet list for the prompt. */
    public static String issues(List<Finding> findings) {
        if (findings.isEmpty()) {
            return "- No rule-based findings; check for any other Java 21 / Spring Boot 3 improvements.";
        }
        return findings.stream()
                .map(f -> "- line %d [%s, %s]: %s. Fix: %s".formatted(f.line(), f.ruleId(), f.severity(), f.message(), f.fix()))
                .collect(Collectors.joining("\n"));
    }
}
