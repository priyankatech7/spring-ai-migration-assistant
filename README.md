# Spring AI Migration Assistant

![CI](https://github.com/priyankatech7/spring-ai-migration-assistant/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-blue)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0-6db33f)

Moving a large estate of Java 8 / Spring Boot 2 microservices to Java 21 / Spring Boot 3 is slow,
repetitive work. This tool speeds it up in two layers:

1. **A deterministic scanner** finds every known upgrade blocker (javax → jakarta, removed Spring
   Security APIs, JUnit 4, old Java levels, renamed properties…) and safely auto-fixes the mechanical ones.
2. **An AI assistant (Spring AI + RAG)** takes the scanner's findings and a curated migration
   knowledge base, then proposes the migrated file and writes JUnit 5 tests for it.

> Built from my experience leading a 35–40 microservice modernisation to Java 21 / Spring Boot 3.5,
> where AI-assisted migration and test generation cut delivery time significantly and lifted test
> coverage from 0% to 80%. This repository is an original, public re-implementation of that approach.

## Why two layers

LLMs are good at rewriting code but can miss things or invent them. Rules are reliable but rigid.
Here the rules decide **what** must change, and the model, grounded in the knowledge base, decides
**how** to rewrite it. Every AI answer lists the risks a reviewer must check.

```mermaid
flowchart LR
    P[Legacy project] --> S[Rule-based scanner<br/>10 rules]
    S -- findings --> R[Report<br/>by severity and rule]
    S -- javax imports --> F[Auto-fixer<br/>dry run / apply]
    S -- findings for one file --> A[MigrationAssistant]
    K[(Knowledge base<br/>Boot 3 · Security 6 · Java 21 · JUnit 5)] -- embeddings --> V[(Vector store)]
    V -- top-4 relevant chunks --> A
    A -- ChatClient + QuestionAnswerAdvisor --> L[LLM]
    L --> O[Migrated file<br/>+ risks to check<br/>+ JUnit 5 tests]
```

## Scanner rules

| Rule | Severity | Detects | Auto-fix |
|---|---|---|---|
| `JAKARTA_NAMESPACE` | Blocker | `javax.persistence`, `validation`, `servlet`, `transaction`, `annotation`… (not JDK `javax.*`) | ✅ |
| `SECURITY_ADAPTER` | Blocker | `extends WebSecurityConfigurerAdapter` | |
| `SECURITY_MATCHERS` | Blocker | `antMatchers`, `mvcMatchers`, `authorizeRequests` | |
| `BOOT_2_PARENT` | Blocker | Spring Boot 2.x parent or BOM in `pom.xml` | |
| `JAVA_VERSION` | Blocker | Java 8 / 11 in Maven or Gradle | |
| `SPRING_FACTORIES` | Blocker | Auto-configuration registered in `spring.factories` | |
| `JUNIT_4` | Major | JUnit 4 imports and `@RunWith` | |
| `RENAMED_PROPERTY` | Major | `spring.redis.*` and other moved properties | |
| `LEGACY_DATE` | Info | `new Date()`, `SimpleDateFormat`, `Calendar` | |
| `FIELD_INJECTION` | Info | `@Autowired` fields | |

## Try it

Prerequisites: Java 21 and Maven 3.9+. The AI endpoints also need an OpenAI API key.

```bash
export OPENAI_API_KEY=sk-...     # only needed for /api/suggest and /api/generate-tests
mvn spring-boot:run
```

The repo includes [`sample-legacy-app`](sample-legacy-app), a small deliberately outdated
banking service (Java 8, Boot 2.7, JUnit 4). Run the requests in [`requests.http`](requests.http):

| Endpoint | What it does | AI? |
|---|---|---|
| `POST /api/scan` | Full report: 25 findings in 9 files for the sample, 16 of them blockers | No |
| `POST /api/fix` | javax → jakarta rewrite; dry run unless `"apply": true` | No |
| `POST /api/suggest` | Migrated version of one file, with summary and risks | Yes |
| `POST /api/generate-tests` | JUnit 5 + Mockito tests for a class | Yes |

Example scan response (trimmed):

```json
{
  "filesScanned": 9,
  "totalFindings": 25,
  "bySeverity": { "BLOCKER": 16, "MAJOR": 5, "INFO": 4 },
  "findings": [
    { "file": "src/main/java/com/example/bank/SecurityConfig.java", "line": 10,
      "ruleId": "SECURITY_ADAPTER", "severity": "BLOCKER",
      "fix": "Declare a @Bean SecurityFilterChain built from HttpSecurity instead of overriding configure()" }
  ]
}
```

Requests can only read inside the configured workspace folder (`app.workspace-root`); paths
that try to escape it are rejected.

### Using a different model
Spring AI makes the model swappable. To run locally with Ollama, replace
`spring-ai-starter-model-openai` with `spring-ai-starter-model-ollama` in `pom.xml` and set
`spring.ai.ollama.chat.options.model` and `spring.ai.ollama.embedding.options.model`.

## Tests

```bash
mvn verify
```

- Scanner and fixer tests run against the sample project and temporary files.
- AI prompt assembly is tested with a stub `ChatModel`, so CI needs no API key and no network.
- Web layer tests cover every endpoint and the workspace path check.

## Project layout

```
src/main/java/com/priyankatech/migration
├── scan        MigrationRule, the rule set, MigrationScanner and its report
├── fix         JakartaImportFixer (javax -> jakarta, dry run or apply)
├── ai          Spring AI config, knowledge base loading (RAG), prompts, MigrationAssistant
└── api         REST endpoints and the workspace path guard
src/main/resources/knowledge   Curated migration guides indexed for retrieval
sample-legacy-app              Outdated demo service to scan and migrate
```

## Roadmap

- Write AI suggestions back as a Git branch with one commit per file
- More rules: `RestTemplate` HttpClient 4, Spring Cloud Sleuth, Hibernate 6 type changes
- Persistent vector store (PGvector) and team-specific knowledge documents
- Run the generated tests automatically and feed failures back to the model

## License

MIT
