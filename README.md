# Expense Service

A service-oriented Kotlin application for recording personal expenses. It combines
a Ktor REST API with a persistent store and a command line client that consumes the
API. The project is built as a Gradle multi-module repository with automated tests,
static analysis, coverage gates, container images and a CI/CD pipeline.

## Modules

| Module | Responsibility |
|---|---|
| `common` | Shared categories, data transfer objects and the error contract |
| `server` | Ktor REST API, business services and Exposed SQL persistence |
| `client` | Command line client calling the API with graceful degradation |

## Technology stack

- Kotlin with coroutines and kotlinx.serialization
- Ktor (Netty) for the REST API
- Exposed over an embedded H2 database locally, PostgreSQL in containers
- JUnit 5, Detekt and Kover for quality
- Docker, Docker Compose and GitHub Actions for delivery

## Build and test

```bash
./gradlew build
./gradlew detekt
./gradlew koverVerify
```

## Run locally

The server starts on port 8080 and creates an embedded H2 database automatically.

```bash
./gradlew :server:run
```

The client can then be used in another shell:

```bash
./gradlew :client:run --args="list"
./gradlew :client:run --args="add --description Lunch --amount 12.50 --category Food"
```

## Run with Docker

```bash
docker compose up --build
```

This starts PostgreSQL and the server, with the schema created on startup.

## REST API

| Method and path | Description | Success |
|---|---|---|
| `GET /api/expenses` | List expenses, optional `category` and `month` filters | 200 |
| `POST /api/expenses` | Create an expense | 201 |
| `GET /api/expenses/{id}` | Fetch one expense | 200 |
| `PUT /api/expenses/{id}` | Update an expense | 200 |
| `DELETE /api/expenses/{id}` | Delete an expense | 204 |
| `GET /api/summary` | Category totals, optional `month` filter | 200 |
| `GET /health` | Liveness probe | 200 |

Validation errors return HTTP 400 and missing resources return 404, both using the
shared `ErrorResponse` body.

## Performance

The probe is reproducible with `./gradlew performanceProbe`; results are stored in
`docs/performance/results.txt`.
