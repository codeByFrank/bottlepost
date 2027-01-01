# Architecture

How Bottlepost is built and why. The requirements are in `requirements.md`.

## Overview

```mermaid
flowchart LR
  B[Browser<br/>React app] -- HTTPS, JSON, session cookie --> S[Spring Boot<br/>REST API under /api]
  S -- serves the built React files --> B
  S -- JPA / Hibernate --> D[(PostgreSQL)]
  B -- login --> G[GitHub OAuth]
```

- One Docker image contains the backend and the built frontend. Spring Boot serves the React files and the API from the same address.
- The frontend talks to the backend only through the REST API under `/api`.
- There is no background job and no message queue.

## Backend

Java 25, Spring Boot 4.2, Maven, Lombok, Spring Data JPA with Hibernate, Spring Security.

| Package | Responsibility |
|---|---|
| `controller` | Receives requests, validates input, calls one service. No business logic. |
| `service` | Business logic: create bottles, compute the state, decide what a user may see. |
| `repository` | Database access with Spring Data JPA. |
| `model` | JPA entities. |
| `dto` | Shapes of requests and responses. Entities never leave the server. |
| `security` | GitHub login, session, access rules. |
| `exception` | One place that turns errors into `ProblemDetail` responses. |

Rules:
- Controller → Service → Repository. A controller never uses a repository directly.
- Every response is a DTO. The DTO for a sealed bottle has no text field, so the text cannot reach the browser (M4).
- Time comes from a `java.time.Clock` bean, never from `LocalDateTime.now()` (R2). Tests use a fixed clock.

## States are computed, not stored

A round is in one of three states. The state is not saved in the database; the service computes it from timestamps on every request.

```mermaid
stateDiagram-v2
  [*] --> WRITING: bottle created
  WRITING --> SEALED: now >= writingEndsAt
  SEALED --> OPENED: now >= opensAt
  OPENED --> [*]: thrown back, the next round starts in WRITING
```

- A bottle's state is the state of its current round, the round with the highest number.

- The creator chooses a writing period of 1 day or 1 to 4 weeks (S4); `writingEndsAt` is the moment of saving plus this period.
- During `WRITING` the author can read and change their own entry; after that nobody can change it.
- Because nothing has to happen at a deadline, the app may sleep on Render for days and still show the right state.

## Data model

```mermaid
erDiagram
  APP_USER ||--o{ BOTTLE : creates
  BOTTLE ||--|{ ROUND : has
  ROUND ||--o{ ENTRY : contains
  APP_USER ||--o{ ENTRY : writes
  ENTRY ||--o{ GOAL : has
  APP_USER {
    UUID id
    String githubId
    String displayName
  }
  BOTTLE {
    UUID id
    String title
    UUID creatorId
    Instant createdAt
  }
  ROUND {
    UUID id
    UUID bottleId
    int number
    Instant writingEndsAt
    Instant opensAt
  }
  ENTRY {
    UUID id
    UUID roundId
    UUID authorId
    String text
    Instant updatedAt
  }
  GOAL {
    UUID id
    UUID entryId
    int position
    String text
    Boolean reached
  }
```

- A bottle has one or more rounds. Creating a bottle creates round 1; throwing it back (S10) adds the next round with a new writing period and opening date. Members and the invite code belong to the bottle and stay; every member writes a new entry per round.
- A member reads an earlier round only if they joined before it was sealed, and only while it is opened: someone who joins in round 2 does not read round 1.
- The text of the first version is an entry written by the creator in round 1.
- The user table is called `app_user`, because `user` is a reserved word in PostgreSQL.
- Members and invitations (S1) have their own tables `bottle_member` and `invitation` (migration `V2`); the existing tables stay as they are. The creator is the first member. An invite code is 32 random hex characters from `UUID.randomUUID()` (122 random bits).
- Goals (S7) have their own table `goal` (migration `V3`): at most 5 per entry, numbered 1 to 5 by `position`, at most 100 characters each. `reached` is `null` until the author marks the goal after the opening. Goals belong to the entry and follow its rules: the author sees their own goals while `WRITING`, nobody sees any while `SEALED`, and from the opening date everyone sees all goals with the entries. When an entry is saved with a new list, existing goals are changed in place and the rest removed, so the unique `(entry_id, position)` is never broken in between.
- A memory link belongs to an entry (migration `V4`): three optional columns `link_url` (https only, at most 2,048 characters), `link_label` (80) and `link_note` (240); label and note only exist together with a url. The server checks scheme, host, lengths and rejects urls with a user name or password; it only stores the url as text and never sends a request to it. The link follows the rules of the entry text: only its author sees it while writing, nobody while sealed, every member of the round after the opening. It is never part of the list of bottles.
- Who may see a bottle is decided by membership: list and detail only return bottles the user is a member of.
- To show who has already written, the server reads only the author ids of a round's entries, never the other texts.
- All times are stored in UTC and converted to the browser's time zone only in the frontend.

## API (first version)

| Method and path | Purpose |
|---|---|
| `GET /oauth2/authorization/github` | Start the GitHub login |
| `POST /logout` | End the session |
| `GET /api/me` | The logged-in user |
| `GET /api/bottles` | Bottles I am a member of, with title, round number, writing end, opening date and state of the current round, without text |
| `POST /api/bottles` | Create a bottle (title, text, optional goals, optional memory link, writing period, opening date after the writing period) |
| `GET /api/bottles/{id}` | One bottle with its members and who has already written; the own text while `WRITING` and when `OPENED`, never while `SEALED`; never another member's text before the opening date; from the opening date all entries with their authors; always the server's current time (`serverTime`), so the countdown also matches in demo mode; all of this for the current round (`round`), plus the earlier rounds the user may read (`earlierRounds`) with their entries |
| `POST /api/bottles/{id}/rounds` | Throw an opened bottle back (S10) with `{ writingPeriod, opensAt }`: starts the next round; only the creator (otherwise `404`); only when the current round is `OPENED` (otherwise `409`); the opening date must be after the new writing period (`400`) |
| `PUT /api/bottles/{id}/entry` | Write or change the own entry, for every member; only while `WRITING`, otherwise `409`; an optional `goals` list replaces the own goals (missing: unchanged, empty: removed); an optional `link` with `{ url, label, note }` sets the memory link (missing: unchanged, empty `url`: removed, not allowed: `400` with the field error `link.url`) |
| `PUT /api/bottles/{id}/entry/goals/{position}` | Mark one of the own goals with `{ reached }`; only when `OPENED`, otherwise `409`; an unknown position gives `404` |
| `GET /api/demo`, `POST /api/demo/forward`, `POST /api/demo/reset` | Demo mode only (S3): show, move forward (`ONE_DAY`, `ONE_WEEK`) or reset the clock; `404` when demo mode is off |
| `GET /api/bottles/{id}/invite` | The invite code; only for the creator |
| `POST /api/invites` | Join a bottle with `{ code }` in the body; a malformed code gives `400`, an unknown one `404`; only while `WRITING`, otherwise `409`; joining twice changes nothing |

Errors:
- Errors are `ProblemDetail` (`application/problem+json`); validation errors list the fields.
- A bottle the user may not see returns `404`, not `403`, so the answer does not reveal that it exists.

## Security

- Login with GitHub through Spring Security OAuth2. Bottlepost stores no passwords; it keeps only the GitHub ID and the display name.
- The session lives on the server; the browser holds only a cookie (`HttpOnly`, `Secure`, `SameSite=Lax`). No token in browser storage.
- CSRF protection stays on; the frontend sends the token with every changing request.
- Secrets (GitHub client secret, database password) come from environment variables, never from the repository.

## Frontend

React 19, TypeScript, Vite, axios.

- All HTTP calls go through one axios client in `src/api/client.ts`; it turns `ProblemDetail` responses into readable error messages.
- Every page shows loading, empty, error and success states.
- A bottle's page has its own address, `/?bottle={id}`; the shore is `/`. Reloading and the browser's back and forward buttons follow it. The address is not an invitation: the server checks the membership on every load.
- During development the Vite proxy forwards `/api` to `http://localhost:8080`.
- Colors, fonts and motion come from the design prototype and live as CSS variables in one file.

## Deployment

```mermaid
flowchart LR
  P[Pull request] --> A[GitHub Actions<br/>build, test, SonarQube]
  A -- merge to main --> H[Docker Hub]
  H --> R[Render<br/>one container]
  R --> N[(PostgreSQL on Neon)]
```

- Render's free plan sleeps after 15 minutes without visitors; the first request then takes about a minute.
- The database runs on Neon's free plan, not on Render's free PostgreSQL, which is deleted after 30 days.

## Decisions

| No. | Decision | Reason |
|---|---|---|
| D1 | One Docker image for backend and frontend | One free service on Render; same address for frontend and API, so no CORS and the session cookie just works. |
| D2 | PostgreSQL with JPA/Hibernate | Relational data (users, bottles, rounds, entries); taught in the course; a second stack next to the MongoDB project TravelBlog. |
| D3 | GitHub login with a session cookie | No own password handling; everyone in the bootcamp has a GitHub account; an `HttpOnly` cookie cannot be read by scripts. |
| D4 | State computed from timestamps | No job that must run at a deadline; correct even after the server slept; one method that is easy to test. |
| D5 | Text and dates belong to a round, not to the bottle | A bottle can later be thrown back for a new round (S10), with all members writing new entries, without rebuilding the database. |
| D6 | Replaceable clock | Deadlines of years can be tested in seconds, and the demo can move time forward. With `BOTTLEPOST_DEMO_MODE=true` the `Clock` bean is an `AdjustableClock` with an offset; otherwise it is the plain system clock. |
| D7 | Database schema with Flyway migrations; Hibernate only validates (`ddl-auto=validate`) | Every schema change is a reviewed SQL file and runs the same locally, in tests and in production; Hibernate never changes the database on its own. |
| D8 | Tests run against a real PostgreSQL with Testcontainers | The tests use the same database as production, so a difference between H2 and PostgreSQL cannot hide a bug. |
| D9 | The sea view places bottles in rows by their order, not at an exact distance from the shore | Sealed bottles are sorted by opening date and fill a grid row by row, the later ones farther out. Every bottle has its own cell, so 20 bottles stay readable at 360 px and never cover each other; the exact dates are written under each bottle. |
| D10 | The address of a bottle is a query parameter, handled with the browser's History API instead of a router library | There is only one page with an address. The server needs no extra route for reloading it, and the app needs no further dependency. |
| D11 | The PDF of an opened bottle comes from the browser's print dialog and a print stylesheet, not from the server | No PDF library to add and keep up to date; paper and PDF look the same; the entries are not sent anywhere a second time. |

## Open decisions

- Database schema: Hibernate `ddl-auto` as in the course, or migrations with Flyway. Decided with the database issue.
- Database in tests: H2 in memory or a real PostgreSQL with Testcontainers. Decided with the backend skeleton (#3).