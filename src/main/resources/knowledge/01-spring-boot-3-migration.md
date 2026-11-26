# Spring Boot 2 to 3 migration guide

## Baseline
- Spring Boot 3 requires Java 17 or later. Target Java 21 (LTS) for new work.
- Spring Boot 3 is built on Spring Framework 6 and Jakarta EE 9/10.
- Upgrade in two steps: first to the latest Spring Boot 2.7.x and fix every deprecation warning, then to 3.x.
- Add `spring-boot-properties-migrator` (runtime scope) temporarily. It logs renamed or removed properties at startup. Remove it after the migration.

## javax to jakarta
Java EE APIs moved from `javax.*` to `jakarta.*`. Common packages:
- `javax.persistence` -> `jakarta.persistence` (JPA entities, `@Entity`, `@Id`, `@Column`)
- `javax.validation` -> `jakarta.validation` (`@NotNull`, `@Valid`, `@Size`)
- `javax.servlet` -> `jakarta.servlet` (filters, `HttpServletRequest`)
- `javax.transaction` -> `jakarta.transaction`
- `javax.annotation.PostConstruct` / `PreDestroy` -> `jakarta.annotation.*`
Packages that are part of the JDK itself do NOT change: `javax.sql`, `javax.crypto`, `javax.net`, `javax.naming`, `javax.xml.parsers`.
Third-party libraries must also be on Jakarta-compatible versions (for example Hibernate 6, Tomcat 10, Jersey 3).

## Auto-configuration registration
`META-INF/spring.factories` entries under `EnableAutoConfiguration` are no longer read.
List auto-configuration classes, one per line, in
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
and annotate them with `@AutoConfiguration`.

## Renamed properties
- `spring.redis.*` -> `spring.data.redis.*`
- `spring.elasticsearch.rest.*` -> `spring.elasticsearch.*`
- `spring.cassandra.*` -> `spring.data.cassandra.*`

## Web layer changes
- Trailing slash matching is off by default: `/customers/` no longer matches `/customers`. Add explicit mappings or redirects if clients rely on it.
- `ResponseEntityExceptionHandler` and `ProblemDetail` support RFC 7807/9457 error bodies; enable with `spring.mvc.problemdetails.enabled=true`.
- Apache HttpClient 4 support in `RestTemplate` was removed; use HttpClient 5 or the new `RestClient`.

## Data and persistence
- Hibernate 6 is the default JPA provider. Check custom dialects, `@Type` usages and ID generators.
- `spring.jpa.hibernate.use-new-id-generator-mappings` was removed.

## Observability
- Spring Cloud Sleuth is replaced by Micrometer Tracing.
- Actuator endpoints and metrics names may differ; check dashboards after the upgrade.
