# Project instructions

## Project

Bottlepost is a time capsule for small groups: members write entries into a bottle during a writing period; once it is sealed, nobody can read them before the opening date, not even the authors. It is the capstone project of a Java and React bootcamp. The requirements are in `docs/requirements.md`, the architecture and its decisions in `docs/architecture.md`.

## Folders

- `backend/`: Spring Boot application (Java 25, Maven)
- `frontend/`: React application (TypeScript, Vite)
- `docs`: requirements, architecture and deployment notes

## Commands

Backend, in `backend/`:

- Start: `./mvnw spring-boot:run`
- Build and test: `./mvnw verify`

Frontend, in `frontend/`:

- Install: `npm install`
- Start: `npm run dev` (the backend must run on port 8080)
- Build with type check: `npm run build`
- Lint: `npm run lint`
- Test: `npm test`

## Before you change anything

- Read the parts of `docs/requirements.md` and `docs/architecture.md` that the task touches.
- If a request conflicts with these documents, point out the conflict before you implement anything.
- Build only what the current issue asks for. Its "Out of scope" section is binding.

## Code rules

- Controller → Service → Repository. Controllers stay thin: they validate input and call one service. Business logic lives in services, data access in repositories.
- Every response is a DTO; entities never leave the server.
- The server decides what a user may see. Before the opening date, no endpoint returns the text of another member's entry; once a bottle is sealed, not even the author's own.
- Time comes from the injected `java.time.Clock`, never from `now()` without a clock.
- Errors are returned as `ProblemDetail`.
- Every public endpoint has at least one test.
- Code, comments and documentation are in English.

## Git rules

- One branch per issue, named after it, for example `feature/3-backend-skeleton`.
- Changes reach `main` only through a pull request. Never push directly to `main`.
- Commit messages are short and end with the issue number, for example `Add health endpoint (#3)`.
- Do not commit, push or open a pull request unless asked.

## Security

- Never commit secrets: passwords, API keys, tokens or `.env` files.
- Secrets come from environment variables; locally from a `.env` file that is listed in `.gitignore`.
- Never print secrets in logs or command output.
- Use invented data only in code, tests and screenshots.
- Login is GitHub OAuth2 with a server-side session; `/api/health` is public, every other `/api` path requires login. Keep CSRF protection on.

## Working with me

- Explain everything you do and why, before you write code.
- Ask me a question from time to time to check that I understand and can follow.
- Keep steps small, so that I can review each one.