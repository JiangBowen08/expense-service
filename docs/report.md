# Assignment 2 Report: Expense Service

## 1. Introduction

Personal spending is easiest to control when every transaction is recorded in one
place and can be summarised on demand. This assignment builds a service-oriented
application that turns a simple expense tracker into a distributed system: a server
exposes the functionality over a REST API backed by a relational database, and a
separate command line client consumes that API rather than touching the database
itself.

The goal was not only to produce working code, but to deliver the system the way a
small engineering team would. This means a clear module boundary, an automated test
suite with a measurable coverage gate, static analysis, reproducible container
images, a continuous integration and delivery pipeline, a versioned release, and a
traceable development process with a project board and documented contributions.

This report explains the requirements, the architecture and the reasoning behind the
main technical choices, then presents the testing, quality, performance and release
evidence, and closes with the team process, the problems encountered, individual
contribution statements and an honest view of the limitations.

## 2. Requirements Analysis

### 2.1 Functional requirements

The system must let a user record expenses, retrieve them, modify or remove them, and
produce a spending summary. These capabilities are split between the server and the
client.

| Number | Requirement |
|---|---|
| F1 | Create an expense with a description, amount, category, date and optional note |
| F2 | List expenses, optionally filtered by category and month |
| F3 | Fetch a single expense by its identifier |
| F4 | Update an existing expense, changing only the supplied fields |
| F5 | Delete an expense |
| F6 | Produce a monthly report with per-category totals and a grand total |
| F7 | Expose a health endpoint so the service can be monitored |
| F8 | Provide a command line client that drives every operation over HTTP |

### 2.2 Non-functional requirements

| Aspect | Requirement |
|---|---|
| Correctness | Invalid input is rejected with a clear, field-level error |
| Reliability | The client degrades gracefully when the server is unreachable |
| Persistence | Data survives a restart through a real relational database |
| Quality | Static analysis is clean and a coverage gate protects the build |
| Reproducibility | The whole system can be built and run from containers |
| Traceability | Every change is committed on a branch and reviewed before merging |
| Performance | Common operations respond within a few milliseconds on a single host |

## 3. Architecture and Design

### 3.1 Module structure

The application is a Gradle multi-module build. Splitting the code into modules makes
the dependency direction explicit: the client is forbidden from depending on the
server, and both depend only on the shared common module.

| Module | Responsibility |
|---|---|
| common | Categories, data transfer objects and the shared error contract |
| server | Ktor REST API, business services and Exposed SQL persistence |
| client | Command line client that calls the API over HTTP |

### 3.2 Layered server

Inside the server, responsibilities are separated into three layers.

| Layer | Components | Responsibility |
|---|---|---|
| Web | Routes, status pages, DTO mapper | HTTP, JSON and status codes |
| Service | Expense service, validation, domain records | Business rules and validation |
| Persistence | Table, repository, database factory | SQL and object mapping |

The service layer talks to the repository through an interface, not to the concrete
SQL implementation. The same interface is implemented by an in-memory fake used in
unit tests. As a result, the business logic can be tested without a database, and the
API can be tested with a fake repository while the SQL code is verified separately.

### 3.3 Request lifecycle and design principles

A typical write request flows through every layer. The web layer receives and
deserialises the JSON body, the service validates it and applies the business rule,
and the repository persists the resulting record. The response is mapped back to a
shared data transfer object and serialised to JSON.

Three principles guided the design. First, money and dates are carried as text so
that decimal values stay exact and never suffer floating-point rounding. Second, every
failure uses one shared error body with a machine-readable code and an optional field
name, which lets the client handle validation, not-found and server errors
uniformly. Third, shared concepts live in common so the server and client can never
silently disagree on the category names or the shape of an error.

## 4. Domain Model and Shared Contracts

### 4.1 Categories

An expense belongs to one of a fixed set of eight categories, defined as an enum in
common. Each category carries a display name and a monthly budget, which the report
uses to flag over-budget spending.

| Category | Monthly budget |
|---|---|
| Food | 1500.00 |
| Transport | 400.00 |
| Housing | 2000.00 |
| Entertainment | 300.00 |
| Education | 500.00 |
| Health | 300.00 |
| Shopping | 600.00 |
| Other | 400.00 |

A resolve helper accepts either the enum name or the display name and ignores case, so
the API is forgiving about how a category is written while still rejecting anything
that is not a known category.

### 4.2 Data transfer objects

The objects exchanged over HTTP are defined once in common.

| Object | Purpose |
|---|---|
| ExpenseDto | An expense as returned to the client, including id and creation time |
| CreateExpenseRequest | Body for creating an expense; date and note are optional |
| UpdateExpenseRequest | Body for an update; every field is optional |
| CategorySummaryDto | One category's count, total, budget and over-budget flag |
| MonthlyReportDto | All category totals, the grand total and the expense count |
| ErrorResponse | The single error body with a code, message and optional field |

Using nullable fields on the update request means the client sends only the fields
that actually change, and the service applies a partial update rather than requiring
the whole record to be resent.

### 4.3 Error contract

The error code enum covers validation, not-found, bad-request, conflict, internal and
service-unavailable conditions. Because the same enum is compiled into both sides,
the client can map a server response to a specific exception and decide whether the
operation can be retried or the user must correct their input.

## 5. Persistence Design

### 5.1 Relational schema

Each expense is stored in one table. The columns mirror the domain record while
keeping the amount in an exact decimal type.

| Column | Type | Notes |
|---|---|---|
| id | long, auto increment | Primary key |
| description | varchar(200) | Required text |
| amount | decimal(12,2) | Exact money value |
| category | varchar(30) | Category name |
| expense_date | date | Calendar date |
| note | varchar(500) | Optional, empty by default |
| created_at | timestamp(6) | Creation instant |

### 5.2 A portable timestamp column

The default instant mapping in the chosen Exposed version generated a DATETIME type,
which the 2.x H2 database no longer accepts, and the compatibility mode that restored
the name asked for nine digits of fractional-second precision, above the H2 limit of
six. Rather than rely on a database-specific workaround, a custom column type was
written. It declares the SQL type as TIMESTAMP(6), converts the value to a SQL
timestamp when writing, and accepts the various temporal representations a driver may
return when reading. Because both H2 and PostgreSQL understand TIMESTAMP(6), the same
mapping runs unchanged on both databases.

### 5.3 Two databases, one code path

The connection is configured through environment variables, with system properties as
a fallback and sensible defaults for local development. On a developer machine the
server uses an embedded H2 database with no setup; in the container composition it
uses PostgreSQL. The schema is created automatically on startup, so a fresh database
is ready to use without manual scripts.

## 6. REST API Design

### 6.1 Endpoints

| Method and path | Description | Success |
|---|---|---|
| GET /api/expenses | List expenses, optional category and month filters | 200 |
| POST /api/expenses | Create an expense | 201 |
| GET /api/expenses/{id} | Fetch one expense | 200 |
| PUT /api/expenses/{id} | Update an expense | 200 |
| DELETE /api/expenses/{id} | Delete an expense | 204 |
| GET /api/summary | Category totals, optional month filter | 200 |
| GET /health | Liveness probe | 200 |

A non-numeric path identifier is rejected as a bad request rather than causing an
unhandled error. List and summary calls accept query parameters, so filtering and
monthly reporting do not require a request body.

### 6.2 Validation and business rules

The service enforces explicit rules before anything is written.

| Field | Rule |
|---|---|
| amount | Must be a number greater than zero with at most two decimal places |
| description | Must be non-empty and at most 200 characters |
| note | At most 500 characters; missing means an empty note |
| date | Must use yyyy-MM-dd; missing defaults to today |
| category | Must resolve to one of the eight known categories |

A failed rule produces a 400 response carrying the offending field, an unknown
identifier produces a 404, and malformed JSON or a malformed identifier produce a
400 through the same error body. This makes the API predictable and gives the client
enough information to show a useful message.

### 6.3 Example interaction

A create request sends a JSON body with the description, amount, category and date.
The server validates the values, stores the record and answers with 201 and the full
expense including its generated identifier and creation time. A later GET on that
identifier returns the same record, and a GET on the summary returns the amount
grouped by category together with the budget comparison.

## 7. Command Line Client

### 7.1 Commands

The client exposes the server operations as text commands.

| Command | Action |
|---|---|
| list | List expenses, with optional category and month |
| add | Create an expense from the supplied options |
| update | Change the given fields of an expense |
| delete | Remove an expense by id |
| summary | Show the monthly report |
| help | Show usage information |

Options are written as key-value pairs such as --description, --amount, --category,
--date and --note. The parser turns the raw arguments into a sealed command object,
which keeps parsing separate from execution and makes both easy to test.

### 7.2 Rendering and graceful degradation

A renderer converts the returned data into readable tables and text. The client never
crashes on a failed call. A validation or not-found response is shown as a clear
message, and if the server cannot be reached at all, the client reports that the
service is unavailable and exits with a non-zero status instead of presenting a stack
trace. This satisfies the requirement that an unavailable service is handled
gracefully.

## 8. Toolchain and Technology Decisions

| Choice | Version | Rationale |
|---|---|---|
| Kotlin | 2.4.21 | Concise, null-safe language with coroutine support |
| Ktor | 3.6.2 | Kotlin-first framework well suited to a small REST service |
| Exposed | 0.59.0 | Type-safe SQL without the weight of a full ORM |
| kotlinx.serialization | 1.13.0 | Native JSON support shared by client and server |
| H2 | 2.5.252 | Zero-setup local and test database |
| PostgreSQL | 16 | Production-grade relational database in containers |
| JUnit | 5.11.4 | Mature platform for the full range of tests |
| Detekt | 2.0.0-alpha.6 | Static analysis and style enforcement |
| Kover | 0.9.11 | Coverage measurement and a build gate |
| Gradle | 9.9.3 | Consistent multi-module build and toolchain management |

The Exposed version deserves a specific note. A newer major release moved the package
namespace and changed the imports used throughout the code. Pinning the last stable
release under the established namespace kept the code aligned with mature
documentation and avoided depending on an unfamiliar API for a small project.

Choosing an embedded H2 database for development and PostgreSQL for deployment gives
the best of both environments: instant feedback while writing code and a
production-grade engine when running the real composition, with no change to the
application code.

## 9. Testing Strategy

### 9.1 Test pyramid

The suite contains 41 tests arranged so that fast, isolated tests form the majority
and slower end-to-end tests are used more sparingly.

| Layer | Test class | Tests | Focus |
|---|---|---|---|
| Server | ExpenseServiceTest | 12 | Validation, rules, filtering and aggregation |
| Server | ExpenseApiTest | 8 | Status codes, JSON and the error contract |
| Server | SqlExpenseRepositoryTest | 5 | Real SQL round trips against H2 |
| Client | CommandParserTest | 8 | Argument parsing and usage errors |
| Client | ExpenseApiClientTest | 4 | HTTP calls and error translation |
| Client | CliEndToEndTest | 4 | Full command execution with a mocked API |

### 9.2 What each kind of test proves

The service tests use an in-memory fake repository, so they exercise the business
rules in isolation and run very quickly. The repository tests use the real Exposed
code against an in-memory H2 database, which catches SQL and mapping errors that a
fake cannot reveal. The API tests start the Ktor application in a test host and
verify the status codes, JSON bodies and the documented error responses, giving a
genuine contract test. On the client, the parser tests cover valid and malformed
arguments, the API client tests verify request handling and exception mapping, and
the end-to-end tests run complete commands against a mocked HTTP boundary.

### 9.3 Coverage

Coverage is aggregated across all modules, including the shared common code that is
exercised indirectly through the server and client tests.

| Metric | Value |
|---|---|
| Line | 81.3% |
| Method | 85.2% |
| Class | 85.9% |
| Instruction | 74.8% |
| Branch | 46.3% |

The line coverage is above the required threshold, and the branch figure is lower
because defensive and error-handling branches are numerous relative to the size of
the project. The aggregate view is more meaningful than a single-module number
because the system is delivered as one application.

## 10. Quality Gates and Static Analysis

Detekt runs against a configured ruleset tuned for the project, with a line length
limit and sensible handling of test code. The analysis reports no unresolved issues.
Kover is configured with a verification rule that fails the build if aggregate line
coverage drops below 80 percent.

Both checks run in continuous integration, so a change that breaks the style or
reduces coverage cannot reach the main branch. The gate is part of the build rather
than a manual review step, which makes the rule reliable and impossible to skip
accidentally.

## 11. Performance Analysis

### 11.1 Method

A standalone probe boots the real server against an in-memory H2 database and drives
load using the JDK HTTP client, so the measured time covers the complete HTTP,
service and SQL path rather than a single function. The probe records the latency of
every request and derives the average, percentiles and throughput.

### 11.2 Results

| Scenario | Samples | Average (ms) | p50 (ms) | p95 (ms) | Throughput (req/s) |
|---|---|---|---|---|---|
| Create (POST) | 200 | 8.38 | 6 | 9 | 119.4 |
| Read by id (GET) | 400 | 4.20 | 4 | 9 | 238.2 |

The write scenario ran on a single thread and the read scenario across eight
threads. Reads are faster because a write also validates input and inserts a row,
whereas a read performs a single lookup. The p95 latency stays below ten
milliseconds for both, which is comfortable for a single-host service at this scale.

### 11.3 Interpretation and limitations

The probe provides a reproducible baseline that can be rerun after future changes to
detect a regression. The numbers describe a single host with an in-memory database
and a small data set, so they should not be read as production capacity. Network
round trips, a larger table and PostgreSQL rather than H2 would all change the
absolute figures, but the relative difference between reads and writes and the low
latency of the core operations are the useful, transferable findings.

## 12. Continuous Integration and Release

### 12.1 Continuous integration

The CI workflow runs on every push to the main and develop branches and on every
pull request to main. It performs static analysis, executes the full test suite and
runs the coverage gate, then stores the coverage report as a build artifact. A green
run therefore means the code is style-clean, functionally correct and above the
coverage threshold.

### 12.2 Release workflow

The release workflow starts when a version tag is pushed. It builds the server
distribution, packages it as an executable archive, logs in to the GitHub Container
Registry, builds and pushes the container image under both the version tag and
latest, and finally creates a release with the archive attached and release notes
generated from the change history. The repository workflow permissions are set to
read and write so that the pipeline can publish the package and the release.

### 12.3 Versioning and artifacts

The release is identified by semantic version tag v1.0.0. Two forms of executable
artifact are produced: a container image published to the registry, and an executable
distribution archive attached to the release. Because the notes are generated from
the commit history, a reader can see what changed without the team maintaining a
separate changelog by hand.

### 12.4 End-to-end path of a change

A change follows one fixed route. It is committed on a feature branch, pushed to a
pipeline that must turn green, reviewed through a pull request, merged into the
protected main branch, and published only when a version tag is applied. This makes
the journey from commit to release fully traceable and keeps the main branch stable.

## 13. Team Process and Collaboration

### 13.1 Branching model

Work was delivered on short-lived feature branches, each merged with a merge commit
so the history preserves the shape of the work rather than flattening it into a line.
The develop branch acted as the integration point, and main received the reviewed,
integrated state. The main branch is protected: it requires a pull request, an
approval and a passing status check, and force pushes and deletions are disabled.

### 13.2 Project board and review

The project board records every work item with its owner and its status, giving a
single view of progress that mirrors the Kanban flow used during development. Each
merge was preceded by a review, so the protected branch and the board together
document how the team coordinated rather than merely showing the final code.

### 13.3 Division of responsibility

The team lead coordinated the architecture and the delivery pipeline. One member
focused on the shared model, the persistence and the service logic together with the
test suite, and the other built the REST API, the command line client and the
performance probe. The board and the contribution statements make this split
auditable.

## 14. Challenges and Solutions

| Challenge | Solution |
|---|---|
| The Gradle wrapper was not executable on Linux, failing CI | Marked the wrapper executable in version control |
| The Docker build omitted the client module, failing configuration | Added the client module to the build context |
| The container registry rejected a mixed-case image name | Lowercased the repository name when building the image |
| The default token could not publish packages | Enabled read and write workflow permissions for the repository |
| The instant column generated an unsupported H2 type | Implemented a portable TIMESTAMP(6) column type |
| A newer Exposed release changed the package namespace | Pinned the stable release under the established namespace |

Several of these issues were only visible in the pipeline, which is itself evidence
of the value of building and testing on every change rather than relying on a single
developer machine.

## 15. Contribution Statements

I, Jiang Bowen, led the team and was responsible for the overall architecture, the
multi-module Gradle build and toolchain, the Docker configuration and the GitHub
Actions pipelines, the repository protection and release process, and the final
report. I confirm that the work attributed to me is my own.

I, Jiang Qilin, was responsible for the shared categories and data transfer objects,
the validation and business service, the Exposed persistence layer and the database
factory, and the unit, integration and contract test suite together with the coverage
configuration. I confirm that the work attributed to me is my own.

I, Zhu Hengan, was responsible for the Ktor REST routes and error handling, the
command line client with its parser and graceful degradation, and the performance
probe, its execution and the analysis of its results. I confirm that the work
attributed to me is my own.

## 16. Limitations and Future Work

The current system authenticates every caller and would benefit from real user
accounts and per-user data. The performance evidence comes from an in-memory
database on one host and could be extended with a sustained, multi-host load test
against PostgreSQL. The reporting could be enriched with trends over time and
budget alerts, and the container image could be signed and scanned as part of the
release. These are natural next steps rather than gaps in the required scope.

## 17. Conclusion

The expense service meets the required scope and delivers it through a credible
engineering process. It provides a documented and validated REST API with persistent
storage, a resilient command line client that shares the domain model, a broad
automated test suite protected by static analysis and a coverage gate, reproducible
containers, and a versioned release with generated notes. The branching model,
protected branch, project board and contribution statements keep the main branch
stable and make every change traceable from the first commit to the published
release.
