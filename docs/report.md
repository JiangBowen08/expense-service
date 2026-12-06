# Assignment 2 Report: Expense Service

## 1. Introduction

This report documents the design, implementation and delivery of the expense
service, a service-oriented Kotlin application. The system consists of a REST API
backed by a persistent database and a separate command line client that consumes
the API. The work was completed by a team of three and delivered through a version
controlled repository with automated testing, quality gates, container images and
a continuous delivery pipeline.

## 2. Architecture and Design

The application is organised as three Gradle modules with clear boundaries.

| Module | Responsibility |
|---|---|
| common | Shared categories, data transfer objects and the error contract |
| server | Ktor REST API, business services and SQL persistence |
| client | Command line client that calls the API |

The server is internally layered. The web layer handles HTTP routing and JSON
mapping, the service layer holds validation and business rules, and the persistence
layer maps domain records to relational tables. Each layer depends on an interface
rather than a concrete implementation, which allows the service and API to be
tested with in-memory fakes.

Monetary amounts and dates are transmitted as text. This keeps decimal values
exact and avoids floating-point rounding on the wire. Every failure is returned
through a single error response body with a machine-readable code and an optional
field name, so the client can handle validation, not-found and server errors
consistently.

## 3. Toolchain Decisions

| Choice | Rationale |
|---|---|
| Kotlin with coroutines | Concise, safe language with first-class asynchronous support |
| Ktor on Netty | Lightweight Kotlin-first framework suited to a small REST service |
| Exposed | Type-safe SQL that maps tables to Kotlin without heavy ORM overhead |
| H2 locally, PostgreSQL in containers | Zero-setup development and a production-grade relational database |
| JUnit 5 | Mature platform for unit, integration and contract tests |
| Detekt and Kover | Enforce style and maintain a measurable coverage gate |
| Docker and GitHub Actions | Reproducible deployment and automated delivery |

The same code runs against both databases because the connection is configured
through environment variables. Timestamps are stored as a SQL TIMESTAMP with six
digits of fractional-second precision, a type accepted by both H2 and PostgreSQL.

## 4. Testing and Quality

The suite contains 41 tests across the server and client, covering service logic,
persistence, API contracts and client behaviour.

| Layer | Focus |
|---|---|
| Service unit tests | Validation, business rules, filtering and report aggregation |
| Persistence tests | Real SQL round trips against an in-memory H2 database |
| API contract tests | Status codes, JSON bodies and the error response contract |
| Client tests | Request handling, error translation and graceful degradation |

Static analysis runs with Detekt and reports no unresolved issues. The aggregated
line coverage is 81.3 percent, and a Kover gate fails the build if line coverage
falls below 80 percent, so low-quality changes cannot be merged.

## 5. Performance Analysis

A standalone probe boots the real server against an in-memory H2 database and drives
load through the full HTTP, service and SQL path. The results below are reproducible
with the `performanceProbe` task.

| Scenario | Samples | Average (ms) | p95 (ms) | Throughput (req/s) |
|---|---|---|---|---|
| Create (POST) | 200 | 8.38 | 9 | 119.4 |
| Read by id (GET) | 400 | 4.20 | 9 | 238.2 |

Reads are faster than writes because a write also validates input and inserts a row.
The p95 latency stays below ten milliseconds for both scenarios, which is adequate
for a single-host service of this scale. The probe gives a repeatable baseline that
can be compared after future changes.

## 6. Continuous Integration and Release

Two workflows run on GitHub Actions. The continuous integration workflow runs on
every push and pull request, executing Detekt, the test suite and the coverage gate.
The release workflow starts when a version tag is pushed: it builds the server
distribution, publishes a container image to the GitHub Container Registry, and
creates a release with an executable archive and release notes generated from the
change history.

A change therefore follows a fixed path: it is committed on a feature branch, pushed
to a green pipeline, reviewed through a pull request, merged, and finally published
when a version tag is applied.

## 7. Team Process

Work was divided into short feature branches, each merged with a merge commit so the
history shows how the system grew. The project board records every work item with its
owner and status, and each merge was preceded by a review. The team lead coordinated
the architecture and delivery while the other members focused on the persistence and
the API and client.

## 8. Contribution Statements

I, Jiang Bowen, led the team and was responsible for the overall architecture, the
multi-module build and toolchain configuration, the Docker and GitHub Actions
delivery, versioning and release, and the final report. I confirm that the work
attributed to me is my own.

I, Jiang Qilin, was responsible for the shared categories and data transfer objects,
the validation and business service, the Exposed persistence layer, and the unit,
integration and contract test suite. I confirm that the work attributed to me is my
own.

I, Zhu Hengan, was responsible for the Ktor REST routes and error handling, the
command line client with graceful degradation, and the performance probe and its
analysis. I confirm that the work attributed to me is my own.

## 9. Conclusion

The expense service meets the required scope: a documented and validated REST API
with persistent storage, a resilient command line client, a comprehensive automated
test suite with quality gates, containerised deployment and a versioned release. The
process kept the main branch stable and made every change traceable from commit to
release.
