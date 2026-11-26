# Java 8 to 21 modernisation guide

Apply these only where they make code clearer. Behaviour must stay the same.

## Records for data carriers
DTOs and value objects with only fields, getters, equals, hashCode and toString become records:
`public record CustomerDto(Long id, String name, String email) {}`
Do not turn JPA entities into records: entities need a no-argument constructor and mutable state.

## Local variable type inference
Use `var` when the type is obvious from the right-hand side: `var customers = new ArrayList<Customer>();`.
Keep explicit types when the right-hand side is a method call whose return type is not obvious.

## Switch expressions
```java
String label = switch (status) {
    case ACTIVE -> "Active";
    case SUSPENDED, BLOCKED -> "On hold";
    case CLOSED -> "Closed";
};
```

## Pattern matching
- `if (obj instanceof Customer c) { ... }` removes the explicit cast.
- Record patterns and switch pattern matching (Java 21) work well with sealed interfaces.

## Text blocks
Multi-line SQL, JSON and templates use `"""` text blocks instead of string concatenation.

## java.time instead of Date and Calendar
- `new Date()` -> `Instant.now()` (a point in time) or `LocalDate.now(clock)` (a calendar date).
- `SimpleDateFormat` (not thread-safe) -> `DateTimeFormatter` (immutable, thread-safe).
- Inject a `Clock` so time-dependent code is testable.
- JPA 3 / Hibernate 6 map `Instant`, `LocalDate` and `LocalDateTime` natively.

## Collections and streams
- `List.of`, `Set.of`, `Map.of` for small immutable collections.
- `stream().toList()` instead of `collect(Collectors.toList())` when an unmodifiable list is fine.
- `Optional.orElseThrow()` instead of `get()`.

## Virtual threads (Java 21)
Spring Boot 3.2+ runs request handling on virtual threads with `spring.threads.virtual.enabled=true`.
Good for blocking I/O-heavy services. Avoid long `synchronized` blocks around blocking calls (they pin the carrier thread); use `ReentrantLock` there.

## Dependency injection
Prefer constructor injection with final fields over `@Autowired` fields. With a single constructor no annotation is needed. It makes dependencies explicit and classes easy to unit test.
