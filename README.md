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
Setup instructions will be added as the services are built.
