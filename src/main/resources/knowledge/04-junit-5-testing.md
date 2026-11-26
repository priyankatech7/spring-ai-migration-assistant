# JUnit 4 to JUnit 5 and testing guide

Spring Boot 3 includes JUnit 5 (Jupiter) only. The vintage engine can run JUnit 4 tests temporarily, but rewrite them.

## Annotation mapping
| JUnit 4 | JUnit 5 |
|---|---|
| `org.junit.Test` | `org.junit.jupiter.api.Test` |
| `@Before` / `@After` | `@BeforeEach` / `@AfterEach` |
| `@BeforeClass` / `@AfterClass` | `@BeforeAll` / `@AfterAll` (static) |
| `@Ignore` | `@Disabled` |
| `@RunWith(SpringRunner.class)` | not needed with `@SpringBootTest`, `@WebMvcTest`, `@DataJpaTest` |
| `@RunWith(MockitoJUnitRunner.class)` | `@ExtendWith(MockitoExtension.class)` |
| `@Test(expected = X.class)` | `assertThrows(X.class, () -> ...)` or AssertJ `assertThatThrownBy` |
| `@Rule TemporaryFolder` | `@TempDir Path dir` |

Test classes and methods no longer need to be public.

## Good unit tests
- Unit-test services with Mockito mocks; do not start a Spring context for them.
- Use slice tests for the web layer (`@WebMvcTest` + `@MockitoBean` for services) and repositories (`@DataJpaTest`).
- Use Testcontainers with `@ServiceConnection` for real databases and Kafka in integration tests.
- Structure each test as Arrange / Act / Assert. Name tests after the behaviour, for example `rejectsPaymentAboveDailyLimit`.
- Cover the happy path, boundaries (zero, maximum, empty, null) and every error branch.
- Use `@ParameterizedTest` with `@CsvSource` for many input combinations.
- Assert with AssertJ for readable messages: `assertThat(result.status()).isEqualTo(SETTLED)`.

## Raising coverage on legacy code
1. Start with characterisation tests that pin current behaviour before refactoring.
2. Prioritise classes with the most business logic and the most change.
3. Remove untestable patterns first: field injection, static calls to `new Date()`, hidden `new` of collaborators.
4. Track coverage per module in SonarQube and fail the build on coverage drops for new code.
