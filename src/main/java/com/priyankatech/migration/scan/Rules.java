package com.priyankatech.migration.scan;

import static com.priyankatech.migration.scan.MigrationRule.endsWith;

import java.util.List;
import java.util.regex.Pattern;

import com.priyankatech.migration.scan.Finding.Severity;

/** The built-in rule set for moving Java 8 / Spring Boot 2 code to Java 21 / Spring Boot 3. */
public final class Rules {

    /** Java EE packages that moved to the jakarta namespace in Jakarta EE 9+ (Spring Boot 3 baseline). */
    public static final Pattern JAVAX_EE_IMPORT = Pattern.compile(
            "^\\s*import\\s+(static\\s+)?javax\\.(persistence|validation|servlet|transaction|annotation\\.(PostConstruct|PreDestroy|Resource)|ws\\.rs|inject|mail|jms|xml\\.bind|websocket)\\b");

    private Rules() {
    }

    public static List<MigrationRule> defaults() {
        return List.of(
                MigrationRule.line("JAKARTA_NAMESPACE", "javax.* to jakarta.* imports", Severity.BLOCKER,
                        endsWith(".java"), JAVAX_EE_IMPORT,
                        "Spring Boot 3 is built on Jakarta EE 9+, where these APIs live under jakarta.*",
                        "Replace the javax. prefix with jakarta. (for example jakarta.persistence.Entity)", true),

                MigrationRule.line("SECURITY_ADAPTER", "WebSecurityConfigurerAdapter removed", Severity.BLOCKER,
                        endsWith(".java"), Pattern.compile("extends\\s+WebSecurityConfigurerAdapter"),
                        "WebSecurityConfigurerAdapter was removed in Spring Security 6",
                        "Declare a @Bean SecurityFilterChain built from HttpSecurity instead of overriding configure()", false),

                MigrationRule.line("SECURITY_MATCHERS", "antMatchers / authorizeRequests removed", Severity.BLOCKER,
                        endsWith(".java"), Pattern.compile("\\.(antMatchers|mvcMatchers|regexMatchers|authorizeRequests)\\("),
                        "antMatchers, mvcMatchers, regexMatchers and authorizeRequests were removed in Spring Security 6",
                        "Use authorizeHttpRequests(auth -> auth.requestMatchers(...)) with the lambda DSL", false),

                MigrationRule.wholeFile("BOOT_2_PARENT", "Spring Boot 2.x", Severity.BLOCKER,
                        endsWith("pom.xml"),
                        Pattern.compile("<artifactId>spring-boot-(starter-parent|dependencies)</artifactId>\\s*<version>2\\."),
                        "Project is on Spring Boot 2.x",
                        "Upgrade to Spring Boot 2.7 first, fix deprecations, then move to 3.x"),

                MigrationRule.line("JAVA_VERSION", "Old Java release level", Severity.BLOCKER,
                        endsWith("pom.xml", "build.gradle"),
                        Pattern.compile("(<java\\.version>|<maven\\.compiler\\.(source|target|release)>|sourceCompatibility\\s*=\\s*['\"]?)(1\\.8|8|11)\\b"),
                        "Spring Boot 3 needs Java 17 or later",
                        "Set the Java release to 21 (LTS)", false),

                MigrationRule.line("JUNIT_4", "JUnit 4 test", Severity.MAJOR,
                        endsWith(".java"), Pattern.compile("^\\s*import\\s+(static\\s+)?org\\.junit\\.(Test|Before|After|BeforeClass|AfterClass|Assert|runner\\.RunWith)\\b|@RunWith\\("),
                        "Spring Boot 3 ships JUnit 5 only; JUnit 4 tests need the vintage engine or a rewrite",
                        "Use org.junit.jupiter.api (@Test, @BeforeEach, Assertions) and @ExtendWith instead of @RunWith", false),

                MigrationRule.line("SPRING_FACTORIES", "Auto-configuration in spring.factories", Severity.BLOCKER,
                        endsWith("spring.factories"), Pattern.compile("EnableAutoConfiguration"),
                        "Spring Boot 3 no longer reads auto-configuration classes from spring.factories",
                        "List them in META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports", false),

                MigrationRule.line("RENAMED_PROPERTY", "Renamed configuration property", Severity.MAJOR,
                        endsWith(".properties"), Pattern.compile("^\\s*spring\\.(redis|elasticsearch\\.rest|cassandra)\\."),
                        "Spring Boot 3 moved data-store properties under spring.data.* (for example spring.redis -> spring.data.redis)",
                        "Rename the property, or add spring-boot-properties-migrator temporarily to find them all", false),

                MigrationRule.line("LEGACY_DATE", "java.util.Date / SimpleDateFormat", Severity.INFO,
                        endsWith(".java"), Pattern.compile("new\\s+(Date|SimpleDateFormat)\\(|\\bCalendar\\.getInstance\\("),
                        "Legacy date API is mutable and not thread-safe",
                        "Use java.time (Instant, LocalDate, DateTimeFormatter)", false),

                MigrationRule.line("FIELD_INJECTION", "Field injection", Severity.INFO,
                        endsWith(".java"), Pattern.compile("^\\s*@Autowired\\s*$"),
                        "Field injection hides dependencies and makes classes hard to test",
                        "Use constructor injection (final fields, single constructor)", false));
    }
}
