# 🎄 Xmas Quiz (Java)

A family Christmas quiz app. A host runs the game, players join from their phones with a short code, and a leaderboard updates live as answers are scored.

It's also a hands-on project for **modern Java and schema-first GraphQL**:

- Java 21: records, sealed interfaces, pattern matching, virtual threads
- Spring Boot 3.5 and Spring for GraphQL: queries, mutations, and subscriptions over WebSocket
- PostgreSQL, Flyway and Spring Data JDBC
- JUnit 5, GraphQlTester and Testcontainers
- React + TypeScript frontend with Apollo Client and GraphQL Code Generator

Architecture choices and trade-offs are recorded in [DECISIONS.md](DECISIONS.md).

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 | e.g. `winget install EclipseAdoptium.Temurin.21.JDK` |
| Docker Desktop | recent | Runs Postgres locally and in Testcontainers |
| Node.js | 20+ | Frontend, from Phase 4 |

You don't need to install Gradle: use the wrapper (`./gradlew`, or `gradlew.bat` on Windows).

## Run locally

```bash
# 1. Start Postgres
docker compose up -d postgres

# 2. Run the backend (http://localhost:8080)
cd backend
./gradlew bootRun
```

Then open:
- GraphiQL: http://localhost:8080/graphiql. Try `{ apiVersion }`
- Health: http://localhost:8080/actuator/health

**No local Postgres?** `./gradlew bootTestRun` starts the app against a throwaway Testcontainers Postgres instead (see `TestXmasQuizJavaApplication`).

## Test

```bash
cd backend
./gradlew test      # Docker must be running (Testcontainers)
```

## Project layout

```
backend/                     Spring Boot app (Gradle, Kotlin DSL)
  gradle/libs.versions.toml  version catalog
  src/main/java/dev/xmasquiz/
    common/                  shared GraphQL bits (errors, scalars, pagination)
    security/                token auth
    quiz/ game/ answer/ leaderboard/ export/   feature packages (added per phase)
  src/main/resources/
    graphql/*.graphqls       the schema: the API contract
    db/migration/            Flyway SQL migrations
frontend/                    React + TS (Phase 4)
docker-compose.yml           local Postgres (later: full stack)
DECISIONS.md                 architecture decision log
```

## Roadmap

- [x] Phase 0: project setup
- [ ] Phase 1: schema and quiz/question CRUD
- [ ] Phase 2: games, join codes, answers, scoring
- [ ] Phase 3: live leaderboard via subscriptions
- [ ] Phase 4: React frontend
- [ ] Phase 5: hardening (error model, pagination, DataLoader, limits, CI)
