# Deployment

Bottlepost runs as one Docker container on Render. The image contains the backend and the built frontend; Spring Boot serves both from the same address.

Live: https://bottlepost.onrender.com

## How a deployment runs

Every push to `main`, that is every merged pull request, starts `.github/workflows/deploy.yml`:

1. Log in to Docker Hub with an access token.
2. Build the image from the `Dockerfile` and push it as `frankdavidlee/bottlepost:latest`.
3. Call the Render deploy hook; Render pulls the new image and restarts the service.

Pull requests only run `.github/workflows/ci.yml` (build and tests); they never deploy.

## The image

The `Dockerfile` has three stages:

1. Node builds the frontend (`npm ci --ignore-scripts`, `npm run build`).
2. A JDK builds the backend with Maven; the frontend build is copied into `src/main/resources/static`.
3. A Java runtime image runs the jar as its own user `bottlepost`, not as root, with `-XX:MaxRAMPercentage=75` for the 512 MB of Render's free plan.

Build and run locally:

```bash
docker build -t bottlepost .
docker run --rm -p 8080:8080 bottlepost
```

## GitHub Actions secrets

Settings → Secrets and variables → Actions. They are never committed.

| Secret | Purpose |
|---|---|
| `DOCKERHUB_USERNAME` | Docker Hub account that owns the image |
| `DOCKERHUB_TOKEN` | Docker Hub personal access token with read and write access |
| `RENDER_DEPLOY_HOOK` | Deploy hook URL of the Render service |

## Render

- Web service from the existing image `docker.io/frankdavidlee/bottlepost:latest`, region Frankfurt, free plan.
- Health check path: `/api/health`. Render switches to a new version only when this path answers 200.
- The free plan sleeps after 15 minutes without visitors; the first request afterwards takes about a minute.

## Database

PostgreSQL 17 on Neon, region Frankfurt. Flyway creates and updates the tables at startup from `backend/src/main/resources/db/migration`.

Environment variables on Render:

| Variable | Value |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<host>/bottlepost?sslmode=require` with the direct (not pooled) host from Neon |
| `SPRING_DATASOURCE_USERNAME` | database user from Neon |
| `SPRING_DATASOURCE_PASSWORD` | database password from Neon |

Locally, Docker Compose starts PostgreSQL from `backend/compose.yaml` on port 5433 when the backend starts. Tests start their own PostgreSQL with Testcontainers. Both need Docker running.

## Login with GitHub

Two OAuth apps on GitHub (Settings → Developer settings → OAuth Apps), because each has its own callback URL:

| App | Callback URL | Used by |
|---|---|---|
| Bottlepost local | `http://localhost:5173/login/oauth2/code/github` | local development |
| Bottlepost | `https://bottlepost.onrender.com/login/oauth2/code/github` | Render |

Environment variables on Render:

| Variable | Value |
|---|---|
| `GITHUB_CLIENT_ID` | client ID of the app "Bottlepost" |
| `GITHUB_CLIENT_SECRET` | client secret of the app "Bottlepost" |
| `SESSION_COOKIE_SECURE` | `true`, so the session cookie is only sent over HTTPS |

Sessions are kept in memory: a restart or a new deployment logs everybody out.

## Demo mode

For a presentation, the clock can be moved forward, so that sealing and opening can be shown live (S3).

| Variable | Value |
|---|---|
| `BOTTLEPOST_DEMO_MODE` | `true` turns demo mode on; missing or `false` keeps it off (default) |

- With demo mode on, every logged-in user sees a banner with "+1 day", "+1 week" and "Reset". The moved time applies to **all** users of this instance.
- The offset lives in memory: a restart or a new deployment resets it.
- Turn it on only for a presentation and off again afterwards. Without demo mode the endpoints under `/api/demo` answer `404`.

## When a token expires

If the Docker Hub token expires, the deploy workflow fails at the login step. Create a new token on Docker Hub and replace the secret `DOCKERHUB_TOKEN`.