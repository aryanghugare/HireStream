# HireStream

[![CI](https://github.com/aryanghugare/HireStream/actions/workflows/ci.yml/badge.svg)](https://github.com/aryanghugare/HireStream/actions/workflows/ci.yml)

An AI-powered job portal built as Java microservices. Candidates search and apply for jobs with their résumés, employers post jobs and review applicants with AI-assisted screening, and admins manage users, companies and job metadata.

## Status

| Part | State |
|---|---|
| Backend: 8 services + gateway, registry, config server | ✅ Built, runs end to end locally |
| AI features (Google Gemini) | ✅ Built |
| Email notifications over Kafka | ✅ Built |
| Frontend (React + TypeScript) | ✅ Done: job seeker (search, saved jobs, apply, applications, résumé editor), employer (company, job posts, applicants with AI screening) and admin (company verification, users, jobs, categories, skills and tags) |
| Semantic job matching (Gemini embeddings + pgvector) | ✅ Built |
| Redis: rate limiting at the gateway, cache for job metadata | ✅ Built |
| CI (GitHub Actions: backend tests, frontend lint + build) | ✅ Built |
| Deployment | 🚧 Planned |

Everything below describes what exists in this repository today. All features are available through the REST API; the web app in `frontend/` is being built.

## Features

**Candidates**
- Sign up, log in, edit profile
- Build several résumés: personal info, work experience, education, projects, skills, languages; choose a default; keep it private, public, or share it by link
- Search open jobs by keyword, category, company, city, country, work mode, job type, experience level, salary and skills
- Apply with a résumé and cover letter, track applications, withdraw
- Save jobs, with live "still open?" status

**Employers**
- Register a company (an admin verifies it before it can post jobs)
- Create, edit, publish, close and delete job postings
- Review received applications: move them through the hiring pipeline, star them, add private notes, open the résumé that was submitted
- See an AI screening of each application, filter by AI result and sort by AI score

**Admins**
- List, suspend, reactivate and delete users
- Verify, reject, suspend and reactivate companies
- See every job; manage job categories, skills and tags

**AI (Google Gemini)**
- Résumé: summary, experience bullet points, review with scores, career feedback, skills gap against a job
- Jobs: description writer, suggestions for requirements / responsibilities / benefits / skills / tags, salary range estimate
- Cover letter from a real job and the candidate's own résumé
- Natural-language job search ("remote java jobs in Pune above 10 lakh" → search filters)
- Automatic screening of every application (see below)
- Semantic job matching: "Recommended for you" from the candidate's résumé and "Similar jobs" on each job page, found by meaning rather than keywords

**Notifications**
- Email to the candidate when an application's status changes, sent from Kafka events

## How it works

- **One entry point.** Every request goes through the API Gateway. It verifies the JWT, checks that the account is still active, and passes the user's id, email and role to the services in `X-User-*` headers. Headers of that name sent by a client are removed first.
- **Role checks in every service.** Each endpoint states which role may call it; a user can only reach their own résumés, applications and jobs.
- **Internal endpoints.** Service-to-service calls (OpenFeign) use `/internal/**`, which the gateway never routes.
- **Database per service.** Services share no tables. Data needed from another service is fetched over HTTP, in one batch call per page where possible, or copied at the time it matters.
- **An application is a snapshot.** The job title, company name and the full résumé are copied into the application when the candidate applies. Editing or deleting the résumé later does not change what the employer sees.
- **AI screening.** After an application is saved, screening runs in the background, so applying stays fast and still works if the AI is down. The model gives three part scores; the overall score (50% skills, 30% experience, 20% education) and the shortlist status are computed in code. Résumé text is treated as untrusted input, and contact details are never sent to the model. Failed screenings are retried by a scheduled job.
- **Suspensions take effect quickly.** A suspended or deleted user is rejected at the gateway, and a suspended company's jobs disappear from search and stop taking applications, both within about 30 seconds (the status is cached for that long).
- **Semantic matching (RAG retrieval).** Open jobs are turned into Gemini embeddings (768 numbers each) and stored in PostgreSQL with pgvector and an HNSW index. A résumé is embedded the same way and the nearest jobs by cosine similarity are returned. A scheduled sync re-embeds only jobs whose text changed (tracked by a hash) and drops closed ones; résumé vectors are cached the same way. Results are re-checked against the job service, so a job closed since the last sync never shows up.
- **Rate limiting.** The gateway counts requests in Redis per one-minute window: login and register per IP (20), AI endpoints per user (30, each call costs money), other API calls per user (300). Over the limit it answers 429 with `Retry-After`. Counting is one atomic Lua script, so several gateway instances share the limits. If Redis is down, requests go through (fail open).
- **Caching.** Categories, skills and tags (loaded on almost every page) are cached in Redis for an hour; every admin change clears the cache after the database commit. If Redis is down, the database answers.
- **Status emails.** A status change is published to Kafka only after the database transaction commits; the notification service turns the event into an email.

## Tech Stack

| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Cloud 2025.1 (Eureka, Config Server, Gateway Server MVC, OpenFeign) |
| Security | JWT (jjwt) verified at the gateway, BCrypt password hashing, role checks in each service |
| Data | PostgreSQL 16 (database per service), Spring Data JPA, pgvector for embeddings |
| Messaging | Apache Kafka |
| Cache / rate limiting | Redis 7 (Spring Data Redis, Spring Cache) |
| AI | Google Gemini (REST API) |
| Email | Spring Mail, Mailpit as the local inbox |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS 4, shadcn/ui, Redux Toolkit (RTK Query), React Router, React Hook Form + Zod |
| DevOps | Docker Compose for local infrastructure, GitHub Actions CI |

## Services

| Service | Responsibility |
|---|---|
| Service Registry | Service discovery (Eureka) |
| Config Server | Centralised configuration, read from `config-repo/` |
| API Gateway | Routing, JWT authentication, account status check |
| User Service | Sign-up, login, profiles, admin user management |
| Company Service | Employer companies and their verification |
| Job Service | Jobs, search, categories, skills, tags |
| Resume Service | Résumés and their sections |
| Application Service | Applications, hiring pipeline, notes, AI screening results |
| Preference Service | Saved jobs |
| AI Service | All Gemini calls; job and résumé embeddings for semantic matching |
| Notification Service | Emails from Kafka events |

## API overview

All paths are relative to the gateway, `http://localhost:8080`. Everything except `/auth/**` needs `Authorization: Bearer <token>`.

| Area | Paths |
|---|---|
| Auth | `POST /auth/signup`, `POST /auth/login` |
| Profile | `GET`, `PUT /api/users/me` |
| Companies | `POST /api/companies`, `GET`, `PUT /api/companies/my`, `GET /api/companies`, `GET /api/companies/{id}` |
| Jobs | `GET /api/jobs` (search), `GET /api/jobs/{id}`, `POST /api/jobs`, `GET /api/jobs/my`, `PUT /api/jobs/{id}`, `PATCH /api/jobs/{id}/publish`, `PATCH /api/jobs/{id}/close`, `DELETE /api/jobs/{id}` |
| Job metadata | `GET /api/job-categories`, `/api/job-skills`, `/api/job-tags` |
| Résumés | `/api/resumes` and `/api/resumes/{id}/work-experiences`, `educations`, `projects`, `skills`, `languages` |
| Applications (candidate) | `POST /api/applications`, `GET /api/applications/my`, `GET /api/applications/{id}`, `PATCH /api/applications/{id}/withdraw` |
| Applications (employer) | `GET /api/applications/received`, and under `/api/applications/received/{id}`: `status`, `star`, `notes`, `resume`, `screening` |
| Saved jobs | `POST`, `DELETE /api/preferences/saved-jobs/{jobId}`, `GET /api/preferences/saved-jobs`, `GET /api/preferences/saved-jobs/ids` |
| AI | `/api/ai/resume/*`, `/api/ai/jobs/*`, `/api/ai/applications/cover-letter`, `/api/ai/search`, `/api/ai/match/jobs` (+ `/{jobId}/similar`), `GET /api/ai/status` |
| Admin | `/api/admin/users`, `/api/admin/companies`, `/api/admin/jobs`, `/api/admin/job-categories`, `/api/admin/job-skills`, `/api/admin/job-tags` |

## Getting Started

### Prerequisites
Java 21, Docker (for Postgres, Kafka and Mailpit). Maven comes with the repo (`./mvnw`).

### 1. Configure secrets
```bash
cp docker/.env.example docker/.env   # then set your own DB password, JWT_SECRET (openssl rand -base64 48) and admin login
```
`docker/.env` is git-ignored. Configuration for every service lives in `config-repo/` and is served by the config server; secrets come only from environment variables.

For the AI features, also set `GEMINI_API_KEY` (a free key from Google AI Studio works). Without it everything else still runs and the AI endpoints answer 503. The model can be changed with `GEMINI_MODEL`.

### 2. Start the infrastructure
```bash
docker compose -f docker/docker-compose.yml up -d
```

### 3. Start the services
Load the env vars into your shell, build once, then start each service in its own terminal (registry and config server first):
```bash
set -a; source docker/.env; set +a
./mvnw -DskipTests install

./mvnw -pl cloud/service-registry spring-boot:run
./mvnw -pl cloud/config-server spring-boot:run
./mvnw -pl cloud/api-gateway spring-boot:run
./mvnw -pl services/user-service spring-boot:run      # and the same for any other service
```
All API calls go through the gateway at `http://localhost:8080` (`/auth/signup`, `/auth/login`, then `Authorization: Bearer <token>`). Emails sent while developing appear in Mailpit at `http://localhost:8025`.

### 4. Start the frontend
```bash
cd frontend
cp .env.example .env.local
npm install
npm run dev        # http://localhost:5173
```
See `frontend/README.md` for details.

### Ports
| Component | Port | Database (host port) |
|---|---|---|
| API Gateway | 8080 | — |
| Service Registry (Eureka) | 8761 | — |
| Config Server | 8888 | — |
| User Service | 8081 | `hirestream_user` (5441) |
| Company Service | 8082 | `hirestream_company` (5442) |
| Job Service | 8083 | `hirestream_job` (5443) |
| Resume Service | 8084 | `hirestream_resume` (5444) |
| Application Service | 8085 | `hirestream_application` (5445) |
| Preference Service | 8086 | `hirestream_preference` (5446) |
| AI Service | 8087 | `hirestream_ai` (5447, pgvector) |
| Notification Service | 8088 | — |
| Kafka | 9092 | — |
| Redis | 6379 | — |
| Mailpit (dev email inbox) | 8025 (web), 1025 (SMTP) | — |

Service-to-service endpoints live under `/internal/**` and are never routed by the gateway.

### Settings worth knowing
| Variable | Default | Purpose |
|---|---|---|
| `GEMINI_API_KEY` | empty | Enables the AI features |
| `GEMINI_MODEL` | `gemini-3.5-flash` | Gemini model used for text generation |
| `GEMINI_EMBEDDING_MODEL` | `gemini-embedding-001` | Embedding model for job matching |
| `APP_TIME_ZONE` | `Asia/Kolkata` | Time zone in which application deadlines are judged |
| `RATE_LIMIT_ENABLED` | `true` | Turns the gateway rate limits on or off (limits are in `config-repo/api-gateway.yml`) |
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis used for rate limiting and caching |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Frontend origins the gateway accepts |

### Tests
```bash
./mvnw verify
```
146 unit tests (JUnit 5, Mockito, AssertJ) across the gateway and every service. The Gemini client is tested against a small local HTTP server standing in for Gemini (answers, code fences, 429, 500, timeouts, embeddings).

## Known limitations

- Services trust the `X-User-*` headers, so only the gateway may be reachable from outside; service ports must stay private when deployed.
- Rate limits count by the connecting IP; behind a proxy, `server.forward-headers-strategy` must be set so the real client IP is used.
- No email verification, password reset or logout; a token is valid for 24 hours.
- Job search requires a login.
- Database tables are created by Hibernate (`ddl-auto: update`); there are no migrations yet.
- A status-change event can be lost if the application service stops right after the database commit (no outbox yet).
- There are unit tests only (no integration tests with real databases, Kafka or Redis yet); those parts were checked by running the whole system.
