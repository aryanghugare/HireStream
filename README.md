# HireStream

An AI-powered job portal built as Java microservices. Candidates search and apply for jobs with their résumés, employers post jobs and review applicants with AI-assisted screening, and admins manage users, companies and job metadata.

> 🚧 **Work in progress**: being built step by step.

## Features
- **Candidates:** job search, multiple résumés, apply flow, saved jobs, application tracking
- **Employers:** company profile, job postings, applications, AI candidate screening
- **Admins:** dashboard, user and company management, job categories / skills / tags
- **AI (Google Gemini):** résumé analysis, candidate scoring and shortlisting, job description and cover-letter help
- **Notifications:** email updates on application status changes via Kafka

## Tech Stack
| Layer | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Spring Cloud (Eureka, Config Server, API Gateway, OpenFeign) |
| Security | Spring Security, JWT |
| Data | PostgreSQL (database per service), Spring Data JPA |
| Messaging | Apache Kafka |
| AI | Google Gemini |
| Frontend | React, Redux Toolkit, React Router, Tailwind CSS, shadcn/ui |
| DevOps | Docker, Docker Compose |

## Services
| Service | Responsibility |
|---|---|
| Service Registry | Service discovery (Eureka) |
| Config Server | Centralised configuration |
| API Gateway | Routing and JWT authentication |
| User Service | Registration, login, roles |
| Company Service | Employer companies |
| Job Service | Jobs, categories, skills, tags |
| Resume Service | Résumés, experience, education, projects, skills |
| Application Service | Applications, status updates, screening |
| Preferences Service | Saved jobs |
| AI Service | Gemini-powered features |
| Notification Service | Email notifications from Kafka events |

## Getting Started

### Prerequisites
Java 21, Docker (for Postgres, Kafka and Mailpit). Maven comes with the repo (`./mvnw`).

### 1. Configure secrets
```bash
cp docker/.env.example docker/.env   # then set your own DB password, JWT_SECRET (openssl rand -base64 48) and admin login
```
`docker/.env` is git-ignored. Configuration for every service lives in `config-repo/` and is served by the config server; secrets come only from environment variables.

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
All API calls go through the gateway at `http://localhost:8080` (`/auth/signup`, `/auth/login`, then `Authorization: Bearer <token>`).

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
| AI Service | 8087 | — |
| Notification Service | 8088 | — |
| Kafka | 9092 | — |
| Mailpit (dev email inbox) | 8025 (web), 1025 (SMTP) | — |

Service-to-service endpoints live under `/internal/**` and are never routed by the gateway.

### Tests
```bash
./mvnw verify
```
