# Bottlepost

[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=codeByFrank_bottlepost&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=codeByFrank_bottlepost)

**Write now, read on the opening date.**

Bottlepost is a time capsule for small groups: friends write messages and goals into a bottle; once it is sealed, nobody can read them before the opening date, not even the authors. Capstone project of the bootcamp "Java Development with AI" (neuefische), built with Java, Spring Boot, PostgreSQL and React.

> Status: in development. Planned finish: January 2027.
**Live:** https://bottlepost.onrender.com (free plan: the first request after a break can take about a minute)

## Documentation

- [Requirements](docs/requirements.md): what Bottlepost does, in the order it is built
- [Architecture](docs/architecture.md): how it is built and why
- [Deployment](docs/deployment.md): how the app gets from a merge to Render

## Tech stack

- Backend: Java 25, Spring Boot 4.2, Spring Security, Spring Data JPA with Hibernate, Maven, Lombok
- Database: PostgreSQL
- Frontend: React 19, TypeScript, Vite, axios
- Delivery: Docker, GitHub Actions, Docker Hub, Render, SonarQube Cloud

## Run locally

Backend (needs Java 25 and Docker running), in the folder `backend`. A local PostgreSQL starts automatically with Docker Compose:

The backend needs a GitHub OAuth app for login (callback `http://localhost:5173/login/oauth2/code/github`). Set its values as the environment variables `GITHUB_CLIENT_ID` and `GITHUB_CLIENT_SECRET`, in IntelliJ in the run configuration. The run configuration's working directory must be `backend`.

```bash
./mvnw spring-boot:run   # starts on http://localhost:8080
./mvnw verify            # builds and runs all tests
```

On Windows use `.\mvnw.cmd` instead of `./mvnw`.

Check that it runs: http://localhost:8080/api/health answers `{"status":"ok"}`.

Frontend (needs Node.js 20.19 or newer), in the folder `frontend`, with the backend running:

```bash
npm install
npm run dev     # starts on http://localhost:5173
npm run build   # type check and production build
npm run lint
npm test        # unit tests with Vitest
```

Check that it runs: http://localhost:5173 shows "Server status: ok".

## How I worked

I designed this project and wrote its foundation and first features myself. I used Claude as a tutor and reviewer: to question my decisions, explain concepts and review my pull requests.

From ticket #19 on I also work with agentic coding, which is part of my bootcamp: Claude implements a ticket on a branch, and I review every change, have it explained, run the checks and open the pull request myself.

The visual design ("the shore": colours, fonts and the bottle drawing) comes from a clickable design prototype that was made with AI help; I chose it as the basis for the app.

---

Developed by Frank David Lee.