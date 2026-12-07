# 🎄 Xmas Quiz (Java)

A family Christmas quiz. The quiz master writes the questions, everyone joins from their phone with a six-letter code, answers race a countdown, and a live leaderboard updates on the TV as answers are marked.

It's also a hands-on project for **modern Java and schema-first GraphQL**:

- **Java 21:** records, sealed interfaces, pattern matching (`switch` with record patterns), virtual threads
- **Spring Boot 3.5 and Spring for GraphQL:** queries, mutations, and subscriptions over WebSocket
- **PostgreSQL, Flyway and Spring Data JDBC,** plus `JdbcClient` for read models
- **JUnit 5, GraphQlTester and Testcontainers:** 80 tests, from unit to end-to-end over WebSocket
- **React + TypeScript** with Apollo Client, graphql-ws and GraphQL Code Generator
- **GitHub Actions CI** with a breaking-schema-change check

Architecture choices and trade-offs are in [DECISIONS.md](DECISIONS.md) (ADR-001 to ADR-014).

## Quick start (everything in Docker)

```bash
docker compose up --build
```

Open http://localhost:3000. Choose **Host a quiz** and sign in with the admin key `dev-admin-key-change-me`. Write a quiz, press **Start a game**, then join from phones on the same network at `http://<your-computer's-IP>:3000/join`.

The ports can be changed with `FRONTEND_PORT` and `BACKEND_PORT`. Set `QUIZ_ADMIN_KEY` to change the admin key.

## Develop locally

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 | e.g. `winget install EclipseAdoptium.Temurin.21.JDK` |
| Docker Desktop | recent | Postgres, and Testcontainers in the tests |
| Node.js | 20+ | Frontend |

You don't need to install Gradle: use the wrapper (`./gradlew`, or `gradlew.bat` on Windows).

```bash
docker compose up -d postgres            # 1. database

cd backend && ./gradlew bootRun          # 2. API on http://localhost:8080 (GraphiQL at /graphiql)
#    or: ./gradlew bootTestRun           #    with a throwaway Testcontainers Postgres instead

cd frontend && npm install && npm run dev   # 3. UI on http://localhost:5173
```

- The Vite dev server proxies `/graphql` (including WebSockets) and `/api` to the backend. If the backend isn't on 8080, start the frontend with `BACKEND_URL=http://localhost:8081 npm run dev`, and the backend with `PORT=8081`.
- After changing a `.graphqls` file, run `npm run codegen` in `frontend/` to regenerate the TypeScript types.

### Try the API in GraphiQL

Open http://localhost:8080/graphiql. In the **Headers** tab, add `{ "Authorization": "Bearer dev-admin-key-change-me" }`:

```graphql
mutation { createQuiz(input: { title: "Christmas 2026" }) {
  __typename
  ... on CreateQuizSuccess { quiz { id title } }
  ... on ValidationError { violations { field message } }
} }
```

## Test

```bash
cd backend && ./gradlew test        # Docker must be running (Testcontainers)
cd frontend && npm run typecheck
```

| Suite | Kind | Covers |
|---|---|---|
| `QuizControllerTest` | `@GraphQlTest` slice, mocked service | Schema ↔ controller binding, `ArgumentValue`, interface types |
| `QuizApiIntegrationTest` | HTTP + Postgres | Authoring flow, typed errors, partial updates, auth |
| `GameApiIntegrationTest` | HTTP + Postgres | A whole game: join, answer, mark, override, finish; game-scoped auth |
| `GameSubscriptionIntegrationTest` | WebSocket + Postgres | Live events and leaderboard; WebSocket auth |
| `QuizBatchLoadingTest` | Spy on the service | N+1 fixed: one batch call per level |
| `PastGamesPaginationTest` | HTTP + Postgres | Keyset pagination with no gaps or duplicates; bad cursors |
| `QueryLimitsTest` | HTTP | Depth and complexity limits |
| `ResultsCsvTest` | REST | CSV export, escaping, 401/403 |
| `FreeTextMatcherTest`, `GameStatusTest`, `ScorerTest` | Unit, parameterised | Marking rules and the state machine |

## How it works

```
Phone / host laptop / TV ──HTTP: queries, mutations──▶ Spring for GraphQL ──▶ services ──▶ Postgres
          ▲                                                    │
          └──── WebSocket: gameEvents, leaderboard ◀── per-game Reactor sink ◀── @TransactionalEventListener
```

- **Roles.** The *admin* (admin key) writes quizzes and creates games. Each game has a *host* token, returned once by `createGame`, which runs only that game. Each *player* gets a token from `joinGame`. Tokens are random, stored only as hashes, and checked per game by `GameAccess` (ADR-010).
- **Game flow.** `LOBBY → QUESTION_OPEN → QUESTION_CLOSED → … → FINISHED`. The server sets each question's deadline and closes it automatically (ADR-011).
- **Marking.** Multiple choice is exact. Free text ignores case, accents, punctuation and a leading "the", and forgives small typos. The host can override any mark.
- **Live updates.** Events are pushed after commit. Clients treat each one as "this changed" and refetch (ADR-012, ADR-013).

## GraphQL design notes (interview crib sheet)

| Topic | Where to look |
|---|---|
| Schema-first, naming conventions, one input and payload per mutation | `backend/src/main/resources/graphql/*.graphqls` |
| Typed errors as result unions; `Result<T>` with record patterns | ADR-006, `common/Result.java` |
| Partial updates: omitted vs `null` (`ArgumentValue`) | ADR-008, `QuizService.updateQuiz` |
| Field-level authorisation (answers hidden from players) | ADR-009, `AnswerVisibilityController` |
| Resolver-level, game-scoped authorisation | ADR-005/010, `GameAccess`, `@PreAuthorize` |
| DataLoader / `@BatchMapping` and the N+1 problem | ADR-014, `QuizController`, `GameController.score` |
| Cursor (keyset) pagination, Relay connection shape | ADR-014, `pastGames`, `common/Cursors.java` |
| Query depth and complexity limits | ADR-014, `common/GraphQlLimits.java` |
| Subscriptions and WebSocket auth | ADR-012, `GameSubscriptionController`, `WebSocketAuthInterceptor` |
| REST alongside GraphQL | ADR-014, `export/ResultsCsvController` |
| Schema evolution | ADR-014, CI `schema` job |

### N+1 demo

1. Set `logging.level.org.springframework.jdbc.core: DEBUG` in `application.yml` and run `{ quizzes { rounds { questions { prompt } } } }`.
2. You'll see 3 SQL queries in total, whatever the number of quizzes and rounds.
3. To see the problem, change `@BatchMapping` on `QuizController.rounds` and `questions` back to `@SchemaMapping`, each taking a single parent. You'll then see one query per quiz plus one per round. `QuizBatchLoadingTest` pins the fixed behaviour.

### Schema evolution

Changes are additive by default. To retire a field:
1. Add its replacement.
2. Mark the old field `@deprecated(reason: "Use X")`, which GraphiQL and codegen surface to clients.
3. Remove it only once clients have stopped using it.

On every pull request, CI runs `graphql-inspector diff` against the base branch and fails on breaking changes such as a removed field or a changed type.

## Project layout

```
backend/                       Spring Boot app (Gradle Kotlin DSL, version catalog)
  src/main/java/dev/xmasquiz/
    common/                    errors, Result, scalars, pagination, query limits
    security/                  bearer tokens, WebSocket auth, error classification
    quiz/                      quiz authoring (Quiz → Round → Question)
    game/                      games, players, answers, scoring, events, subscriptions
    export/                    REST CSV results
  src/main/resources/
    graphql/*.graphqls         the schema: the API contract
    db/migration/              Flyway migrations
frontend/                      React + TypeScript (Vite, Apollo, codegen)
  src/operations.ts            every GraphQL operation the UI sends
  src/gql/                     generated types (committed; CI checks they're current)
.github/workflows/ci.yml       build, tests, codegen check, schema diff
docker-compose.yml             postgres, or the full stack
DECISIONS.md                   architecture decision log
```

## Roadmap

- [x] Phase 0: project setup
- [x] Phase 1: schema and quiz/question CRUD
- [x] Phase 2: games, join codes, answers, scoring
- [x] Phase 3: live leaderboard via subscriptions
- [x] Phase 4: React frontend
- [x] Phase 5: hardening (DataLoader, pagination, limits, REST export, Docker, CI)
- [ ] Stretch: a Kafka event pipeline (see ADR-012 "Scaling out"); scoring rewritten in Kotlin
