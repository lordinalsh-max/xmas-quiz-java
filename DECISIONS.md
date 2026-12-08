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

**Gradle deprecation warning.** The build prints "incompatible with Gradle 10". `--warning-mode all` traces it to `Configuration.setVisible(boolean)`, which is called by a plugin, not by our build script. It goes away when the plugin is updated.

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

---

## ADR-010: Games, join codes and game-scoped tokens
**Context.** A game is hosted from one device and joined from many phones. Nobody should have to create an account.

**Options for identity.**
| | Pros | Cons |
|---|---|---|
| Accounts with passwords or OAuth | Standard, and players could be recognised across games | Far too heavy for a family quiz: sign-up on every phone |
| JWTs | Stateless; no lookup per request | Can't be revoked; claims must be validated carefully; overkill for one server |
| **Opaque random tokens, stored hashed (chosen)** | Simple, revocable (delete the row), nothing to parse | One indexed lookup per request |

**Decision.**
- `createGame` returns a **host token** and `joinGame` a **player token**: 256 random bits, returned once.
- Only the SHA-256 hash is stored. A fast hash is fine for random tokens; slow, salted hashes (bcrypt) protect low-entropy passwords.
- The token becomes a `GamePrincipal(role, gameId, playerId)`. Role checks alone aren't enough, because a host token must only control *its* game. The rules live in a `GameAccess` bean used from SpEL (`@PreAuthorize("@gameAccess.isHost(#input.gameId())")`), which keeps them readable and testable.
- Join codes are 6 characters from an alphabet without look-alikes (no I/1, O/0). The service retries on a collision, and a unique constraint is the final guard.

## ADR-011: Server-side timing, state machine and marking
- **The server owns time.** Opening a question stores `question_deadline`. Answers after the deadline plus 1 second of grace are rejected, whatever the phone's clock says. A `@Scheduled` poller closes expired questions; it's restart-safe because the deadline is in the database. If the host closes the question at the same moment, `@Version` makes one update fail harmlessly.
- **State machine** as a pure function, `GameStatus.after(Command)`, with nested exhaustive `switch` expressions. The whole transition table is one parameterised test.
- **Answers are their own aggregate,** with `UNIQUE (player_id, question_id)`. Submissions insert independent rows instead of contending on the game row.
- **Marking** uses `Scorer`: a `switch` over `record Attempt(Question, AnswerValue)` with nested record patterns, so it reads as a decision table. Free text is normalised (case, accents, punctuation, a leading "the", "&") and allows 1–2 typos by edit distance. The host can override any mark.
- **The leaderboard** is a SQL `SUM … GROUP BY` read model using `JdbcClient`, not a stored column, so it can't drift. Points for the question that's still open are left out, so the leaderboard doesn't reveal who got it right before the reveal.
- **Schema deviation:** `openNextQuestion`, `closeQuestion` and `finishGame` share `GameControlInput` and `GameControlPayload`, because their inputs and outcomes are identical. This is the one exception to "one input and one payload per mutation".

## ADR-012: Live updates with subscriptions and per-game sinks
**Options for fan-out.**
| | Pros | Cons |
|---|---|---|
| **In-memory Reactor `Sinks.Many` per game (chosen)** | No extra infrastructure; microsecond latency; easy to test | Single instance only; events are lost on restart |
| Postgres `LISTEN/NOTIFY` | Works across instances with the database we already have | Payload limits; one connection per listener; more code |
| Kafka / Redis pub-sub | Scales out; Kafka keeps a replayable history | Another service to run, for a family quiz |

**Decision.** One multicast sink per game, fed by a `@TransactionalEventListener`. Events are pushed only **after commit**, so a subscriber that re-reads never sees uncommitted or rolled-back state.
- Events carry IDs only. The GraphQL `game` field on each event loads the current state, so clients treat an event as "this changed".
- `directBestEffort`: a slow subscriber drops events rather than slowing the others. Because events mean "re-read", a dropped event costs freshness, not correctness.
- The `leaderboard` subscription emits the current board immediately, then again after any event that can change scores.

**WebSocket authentication.** Browsers can't set headers on a WebSocket, so the graphql-ws client sends `{ "Authorization": "Bearer …" }` in `connection_init`. `WebSocketAuthInterceptor` authenticates once per connection and passes the `Authentication` to each operation as a GraphQL context value. Subscription resolvers check access explicitly, and a resolver maps failures to the same `UNAUTHORIZED`/`FORBIDDEN` classifications HTTP uses. Subscriptions should select only public fields; clients re-query over HTTP for host-only data.

**Scaling out (the Kafka stretch goal).** Publish `GameEvent`s to a topic keyed by `gameId`. Each instance consumes the topic and emits into its local sinks; the rest of the code is unchanged.

## ADR-013: Frontend with Apollo Client, graphql-ws and GraphQL Code Generator
**Client options.**
| | Pros | Cons |
|---|---|---|
| **Apollo Client (chosen)** | The most common choice in enterprise codebases; normalised cache keyed by `__typename` + `id`; mature subscription support | Larger bundle; the cache needs some configuration (list merge policies, key fields) |
| urql | Small; simple document cache by default; good codegen support | Less common in larger organisations |
| TanStack Query + `graphql-request` | Simple and familiar | No normalised cache; subscriptions are DIY |

**Decisions.**
- **Codegen reads the backend's `.graphqls` files directly** (client preset), not a running server. Every operation is validated against the schema at build time, and payload unions become TypeScript discriminated unions, so `switch (payload.__typename)` is type-checked. The generated `src/gql/` is committed, and CI fails if it's stale.
- **One Apollo client per token** (admin, host or player), created in the page that needs it. Queries and mutations use HTTP with an `Authorization` header; subscriptions use graphql-ws with the token in `connectionParams`.
- **Events trigger a refetch.** The phone and host views subscribe to `gameEvents` and re-run their own query over HTTP. That query carries the caller's token, so host-only fields work, and the UI can never drift from the server. The TV board uses only the public `leaderboard` subscription and needs no token.
- **Tokens are stored in `localStorage`,** so a refreshed phone stays in the game. The tokens are random and scoped to one game, which limits what an XSS leak could do; a production system would prefer `HttpOnly` cookies.
- **Dev proxy:** Vite proxies `/graphql`, including the WebSocket upgrade, to the backend, so the browser sees one origin and no CORS configuration is needed.

## ADR-014: Hardening the GraphQL API
- **N+1 → DataLoader.** `Quiz.rounds`, `Quiz.questionCount`, `Round.questions` and `Player.score` use `@BatchMapping`. graphql-java collects every parent in the response and the method loads all their children with one `IN (...)` query. Listing *n* quizzes went from 1 + n + (one per round) queries to 3. The batch method returns one value per parent, in order. The alternative of SQL joins in the parent query couples resolvers to each other and over-fetches when the client doesn't select the children. `QuizBatchLoadingTest` pins the behaviour.
- **Cursor pagination** for `pastGames`, in the Relay connection shape (`edges { cursor node }`, `pageInfo`). It's *keyset* pagination on `(finished_at, id)` with a matching partial index: the cost doesn't grow with the page number, and rows added while paging don't shift pages. OFFSET pagination does both. Cursors are opaque Base64, so the format can change. It fetches `first + 1` rows to learn `hasNextPage` without a `COUNT`.
- **Query limits.** `MaxQueryDepthInstrumentation` (20) and `MaxQueryComplexityInstrumentation` (500) reject abusive queries before execution. Depth matters mostly for introspection, which nests without limit; the app schema itself has no cycles. Next steps would be per-field complexity weights (e.g. list fields × `first`), persisted queries, and turning off GraphiQL and introspection in production.
- **REST alongside GraphQL.** `GET /api/games/{id}/results.csv` is a file download: a link can save it, and it gets a proper content type, filename and HTTP caching, none of which fit a JSON GraphQL response. The same services and `GameAccess` rules apply. REST returns proper 401/403 status codes, while GraphQL reports the same failures in the body. CSV fields are escaped per RFC 4180 and defused against spreadsheet formula injection.
- **Schema evolution.** Changes are additive. Deprecate with `@deprecated(reason:)` before removing anything. CI runs `graphql-inspector diff` against the base branch, and CI also fails if any schema field lacks a resolver (Spring's schema inspection report).
- **Containers.** Multi-stage images (JDK → JRE; Node → nginx). nginx serves the SPA and proxies `/graphql`, including the WebSocket upgrade, and `/api` to the backend. The JVM sizes its heap from the container's memory limit. The backend honours `PORT`, the convention on container platforms.
