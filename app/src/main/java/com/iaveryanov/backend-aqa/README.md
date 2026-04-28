# Backend AQA Learning API

Kotlin/Ktor backend for a mobile learning system in automated testing.

## Implemented Features

- Authentication and authorization:
  - `POST /auth/register`
  - `POST /auth/login`
  - JWT middleware via `Authorization: Bearer <token>`
- Courses, modules, and tasks management (CRUD).
- User progress and task submission tracking.
- Analytics events and user analytics summary.
- Sandbox validation API (template-based, no arbitrary code execution).
- Health endpoint for cloud probes: `GET /health`.

## Tech Stack

- Kotlin
- Ktor
- Exposed ORM
- PostgreSQL
- JWT auth
- Gradle

## Quick Start

### 1) Configure environment

Application supports defaults from `application.conf` and env overrides:

- `PORT`
- `DATABASE_JDBC_URL`
- `DATABASE_DRIVER` (optional, autodetected by JDBC url)
- `DATABASE_USER`
- `DATABASE_PASSWORD`
- `DATABASE_MAX_POOL_SIZE`
- `JWT_ISSUER`
- `JWT_AUDIENCE`
- `JWT_REALM`
- `JWT_SECRET`

Example:

```bash
export PORT=8080
export DATABASE_JDBC_URL=jdbc:postgresql://localhost:5432/aqa_learning
export DATABASE_DRIVER=org.postgresql.Driver
export DATABASE_USER=postgres
export DATABASE_PASSWORD=postgres
export DATABASE_MAX_POOL_SIZE=10
export JWT_SECRET=super-secret-key
```

### 2) Run service

```bash
gradle run
```

### Run tests

```bash
gradle test
```

### 3) Check service

```bash
curl http://localhost:8080/health
```

## Mobile Integration Guide

### Base URL

- Local: `http://localhost:8080`
- Staging/Prod: your cloud domain, for example `https://api.example.com`

### Authorization

1. Register user: `POST /auth/register`
2. Login user: `POST /auth/login`
3. Save `token` from login response.
4. Send token in each protected request:

```http
Authorization: Bearer <token>
```

### Main Data Available for Mobile

- Auth token and user session (`/auth/login`, `/auth/me`)
- Courses list and modules (`/courses`, `/courses/{courseId}/modules`)
- Tasks management and submission (`/modules/{moduleId}/tasks`, `/tasks/{taskId}/submit`)
- User progress (`/users/{userId}/progress`, `/me/progress`)
- Analytics (`/analytics/events`, `/users/{userId}/analytics-summary`)
- Sandbox validation (`/sandbox/validate`)

## API Examples

### Register

Request:

```http
POST /auth/register
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "Strong#Pass1"
}
```

Response:

```json
{
  "message": "User registered successfully"
}
```

### Login

Request:

```http
POST /auth/login
Content-Type: application/json

{
  "email": "user@example.com",
  "password": "Strong#Pass1"
}
```

Response:

```json
{
  "token": "<jwt-token>"
}
```

### Get Courses

Request:

```http
GET /courses
Authorization: Bearer <jwt-token>
```

Response:

```json
[
  {
    "id": 1,
    "title": "UI Test Basics",
    "description": "Selectors, waits and assertions"
  }
]
```

### Submit Task Result

Request:

```http
POST /tasks/10/submit
Authorization: Bearer <jwt-token>
Content-Type: application/json

{
  "taskId": 10,
  "userId": 4,
  "userAnswer": "css=[data-testid='login-button']",
  "isCorrect": true,
  "attemptsCount": 1
}
```

Response:

```json
{
  "taskId": 10,
  "userId": 4,
  "isCorrect": true,
  "attemptsCount": 1
}
```

### Sandbox Validate

Request:

```http
POST /sandbox/validate
Authorization: Bearer <jwt-token>
Content-Type: application/json

{
  "scenarioId": "WAIT_DASHBOARD_VISIBLE",
  "userInput": "wait WebDriverWait(10) visibility dashboard-header"
}
```

Response:

```json
{
  "success": true,
  "hint": "Explicit wait is configured correctly.",
  "explanation": "Input satisfies wait-pattern rules (wait + visibility + timeout)."
}
```

## Cloud Deployment Readiness

### Heroku-ready points

- Reads HTTP port from `PORT`.
- Reads DB/JWT settings from environment variables.
- Has health endpoint `/health`.

### Kubernetes-ready points

- Use container image and expose app port `8080` (or `PORT`).
- Configure readiness/liveness probes to `/health`.
- Inject secrets/config via `Secret` and `ConfigMap`.

## Switching to Real Database

1. Create production PostgreSQL instance.
2. Set secure credentials in environment variables:
   - `DATABASE_JDBC_URL`
   - `DATABASE_USER`
   - `DATABASE_PASSWORD`
3. Set strong JWT secret with `JWT_SECRET`.
4. Set PostgreSQL driver explicitly with `DATABASE_DRIVER=org.postgresql.Driver` if needed.
5. Keep `SchemaUtils.create(...)` for bootstrap only in controlled environments. For production, move to explicit migrations (Flyway/Liquibase recommended).

## Endpoint Summary

- Public:
  - `GET /health`
  - `POST /auth/register`
  - `POST /auth/login`
- Protected (JWT):
  - `GET /auth/me`
  - `GET /courses`
  - `POST /courses`
  - `PUT /courses/{courseId}`
  - `DELETE /courses/{courseId}`
  - `GET /courses/{courseId}/modules`
  - `POST /courses/{courseId}/modules`
  - `PUT /modules/{moduleId}`
  - `DELETE /modules/{moduleId}`
  - `POST /modules/{moduleId}/tasks`
  - `PUT /tasks/{taskId}`
  - `DELETE /tasks/{taskId}`
  - `GET /me/progress`
  - `POST /users/{userId}/progress`
  - `GET /users/{userId}/progress`
  - `POST /tasks/{taskId}/submit`
  - `POST /analytics/events`
  - `GET /users/{userId}/analytics-summary`
  - `POST /sandbox/validate`
