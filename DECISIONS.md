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

## ADR-003: Persistence with Spring Data JDBC, as three small aggregates
**Context.** Quizzes contain rounds, and rounds contain questions. Phase 2's answers will reference question IDs, so a question's ID must not change when it's edited.

**Options.**
| | Pros | Cons |
|---|---|---|
| **Spring Data JDBC (chosen)** | Entities can be immutable records. No proxies, lazy loading or persistence context: what you save is what runs. Repositories are still derived from method names | You design aggregate boundaries yourself. It saves an aggregate by deleting and re-inserting its child rows. No dirty checking |
| JPA / Hibernate | The industry default. Dirty checking, caching, and rich mapping including inheritance | Entities can't be records. Lazy loading inside GraphQL resolvers hits `LazyInitializationException`, or needs open-session-in-view. Generated SQL is harder to predict, so N+1 is easy to miss |
| `JdbcClient` / jOOQ | Full control over SQL. jOOQ adds type safety | More code to write, and no repository abstraction |

**Decision.** Spring Data JDBC with **three aggregates: `Quiz`, `Round` and `Question`**, linked by ID and foreign keys with `ON DELETE CASCADE`.
- One big `Quiz` aggregate was rejected because of the delete-and-re-insert behaviour: every edit would give every question a new ID.
- **Choices are a value object inside the question row** (a `TEXT[]` column). Their ID is derived as `"<questionId>:<index>"`.
- Both question kinds share one table, with a `kind` discriminator and a CHECK constraint that each row has exactly the columns for its kind.
- `QuestionRow` (the flat persistence record) converts to and from the sealed `Question` domain types with exhaustive `switch` expressions.

**Consequences.**
- Positions are kept gap-free with a single `UPDATE … SET position = position - 1`, which needs the unique constraint to be `DEFERRABLE INITIALLY DEFERRED`.
- `@Version` gives optimistic locking.
- Concurrent adds to the same round could both pick the same "next position". The unique constraint rejects the second one, which is acceptable for one admin.

**Interview angle.** In JPA the equivalent N+1 shows up as lazy `@OneToMany` collections. The usual fixes are fetch joins, `@EntityGraph`, or batch fetching.

---

## ADR-006: Error model with typed payload unions
**Options.**
| | Pros | Cons |
|---|---|---|
| Top-level `errors` only | Simple and conventional | Untyped (stringly-typed `extensions`). Clients easily ignore them. Codegen can't help |
| `userErrors: [UserError!]!` on every payload (Shopify style) | Simple and typed | The payload fields are all nullable, and clients can forget to check the list |
| **Result unions (chosen)** | Every outcome is a typed member. Clients must handle each one (`__typename`), and codegen produces discriminated unions | More schema types per mutation |

**Decision.** Each mutation returns `XxxPayload = XxxSuccess | <expected errors>`. All errors implement `interface UserError { message }`, so a generic client can show any error with `... on UserError { message }`.
- **The rule:** an error goes in the payload if the user can fix it by changing their input (validation, not found). Authentication and authorisation failures, malformed queries and bugs are top-level errors.
- **In Java,** services return a sealed `Result<T> = Success | Failure(UserError)` instead of throwing for expected failures. `Result.toPayload(...)` turns it into a union member with a `switch` over record patterns. The union member is chosen from the Java class name, so payload record names match the GraphQL type names exactly.
- **Validation** uses Bean Validation annotations on the input records, called explicitly through `InputValidator`. `@Valid` would throw and produce a top-level error instead. Cross-field rules, such as "correctIndex must point into choices", are checked in the service, and all violations are returned together.

---

## ADR-007: Question kinds, with one interface and separate mutations per kind
**Output.** `interface Question` implemented by `MultipleChoiceQuestion` and `FreeTextQuestion`. In Java, `sealed interface Question permits ...` with records whose names match the GraphQL types.

**Input options.**
- A `@oneOf` input "union" (`kind: { multipleChoice | freeText }`): one mutation, but a newer spec feature, and the service has to branch on the kind at runtime.
- **Separate mutations per kind (chosen):** `addMultipleChoiceQuestion`, `addFreeTextQuestion` and the matching updates. Every input is fully typed with no runtime kind checks.

The cost of separate mutations is that their number grows with each kind. That's acceptable because no more kinds are expected. Updating a question through the other kind's mutation returns `NotFoundError`.

---

## ADR-008: Partial updates and the three states of a nullable field
**Rule.** In `Update…Input`, every field is optional and omitting it leaves the value unchanged. For a **nullable** field such as `Quiz.description`, a request can do three different things:

| Request | Meaning |
|---|---|
| field omitted | leave it unchanged |
| `description: null` | clear it |
| `description: "text"` | set it |

A plain Java `String` can't tell the first two apart, because both arrive as `null`. Spring for GraphQL's `ArgumentValue<String>` can: `isOmitted()` vs `isPresent()`/`value()`. Non-nullable fields such as `title` just use `null` to mean "unchanged", since clearing them isn't allowed.

**Alternatives.**
- Full-replace updates (`PUT` semantics): simple, but clients must resend everything, and concurrent edits clobber each other.
- Explicit `clearDescription: Boolean`: clunky.
- JSON Merge Patch: not idiomatic in GraphQL.

---

## ADR-009: Field-level authorisation for answers
Quiz operations are protected with a class-level `@PreAuthorize("hasRole('ADMIN')")`. `correctChoice` and `acceptedAnswers`, however, are resolved wherever a question appears, including (from Phase 2) a player's view of the current question. Those two fields therefore **return null** for anyone who isn't admin or host. They don't raise an error, which would fail the whole question.

**Gotcha.** Spring for GraphQL's default data fetcher resolves a field from any getter or record component with the same name. `FreeTextQuestion.acceptedAnswers()` would leak unless the field is mapped explicitly, so both answer fields always have explicit `@SchemaMapping`s. The multiple-choice answer is stored as `correctIndex`, which is not exposed, rather than `correctChoice`.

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
