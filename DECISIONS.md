# Architecture Decision Log

Short records of the main choices, the options considered and the trade-offs. They're written so I can explain them in an interview.

Format for each entry: **Context → Options → Decision → Consequences**.

---

## ADR-001: Spring Boot 3.5 rather than 4.x
**Context.** The brief asked for Spring Boot 3.x. As of Dec 2026, Spring Initializr only generates Boot 4.x, and Boot 3.5's free (OSS) support ended in mid-2026. Commercial support continues.

**Options.**
| | Pros | Cons |
|---|---|---|
| **Boot 3.5.16** | Matches the brief. Much existing enterprise code and documentation is 3.x. Spring for GraphQL 1.4 and Jackson 2 are stable and well documented | No more OSS patches. Diverges from what Initializr generates |
| Boot 4.2 | Current and supported. Spring Framework 7, JSpecify null-safety, Jackson 3, Spring for GraphQL 2.x | New major version: some APIs, starters and artifact names changed, and fewer examples are available |

**Decision.** Boot 3.5.16. I generated the skeleton with Initializr on 4.2, then pinned it back to 3.5.16. The starters differ: Boot 4 split them into finer modules (`starter-webmvc`, `starter-flyway`, per-starter `-test` modules), while 3.5 uses `starter-web`, `flyway-core` and `spring-boot-starter-test`.

**Consequences / interview angle.** Planning a 3 → 4 upgrade:
- Jackson 2 → 3 package rename (`com.fasterxml` → `tools.jackson`)
- the modular starters
- the Spring for GraphQL 2.0 changes
- the Testcontainers 2 module names

The usual approach is to upgrade to the latest 3.5.x first, fix the deprecation warnings, and then move to 4.0. OpenRewrite recipes can automate much of it.

---

## ADR-002: Gradle Kotlin DSL with a version catalog
**Options.** Maven; Gradle Groovy DSL; Gradle Kotlin DSL.

**Decision.** Gradle Kotlin DSL, with `gradle/libs.versions.toml`.

**Why.** It gives type-safe, IDE-completed build scripts and matches the brief. The version catalog keeps versions in one place. Spring's BOM still manages most library versions through the dependency-management plugin, so catalog entries for Spring-managed libraries have no version. The Gradle wrapper jar was checked against Gradle's published SHA-256 before being committed.

**Gotcha found in Phase 0.** `HttpGraphQlTester` is built on `WebTestClient` from `spring-webflux`. A Spring MVC app doesn't have webflux on its classpath, so injecting the tester fails with `NoSuchBeanDefinitionException: WebTestClient`. The fix is to add `spring-webflux` as a **test-only** dependency. That keeps the production app on blocking MVC and virtual threads, while tests use the reactive client.

---

## ADR-003: Persistence with Spring Data JDBC (not JPA)
*Proposed. To be confirmed in Phase 1, with a write-up of the alternatives.*

---

## ADR-004: Package-by-feature
**Options.**
- Package-by-layer (`controller/`, `service/`, `repository/`)
- Package-by-feature (`quiz/`, `game/`, `answer/` …)

**Decision.** Package-by-feature.

**Why.** Code that changes together lives together. Classes can be package-private, so each feature exposes a small public surface. It also maps cleanly onto possible future microservice boundaries, a point to raise in an M&S context.

**Cost.** Shared concerns (errors, security, scalars) need a deliberate `common/` home.

---

## ADR-005: Authorisation at the resolver level
**Context.** GraphQL serves every operation through a single `POST /graphql`, so URL-based security rules can't tell `createQuiz` from `submitAnswer`.

**Decision.** Spring Security handles authentication: a stateless bearer-token filter is added in Phases 1 and 2. Authorisation is enforced on the GraphQL controllers and on sensitive fields. Phase 0 permits everything.
