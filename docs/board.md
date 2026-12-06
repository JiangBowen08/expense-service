# Project Board

The board tracks the work items, owners and status for the expense-service team.
It mirrors the Kanban board used during development and is kept in the repository
for review. Each item was delivered on a feature branch and merged after review.

## Kanban columns

| Backlog | In Progress | Review | Done |
|---|---|---|---|
| - | - | - | All items below |

## Work items

| # | Work item | Owner | Status |
|---|---|---|---|
| 1 | Multi-module Gradle build, toolchain, Detekt and Kover | Jiang Bowen | Done |
| 2 | Shared categories, DTOs and error contract | Jiang Qilin | Done |
| 3 | Expense service, validation and business rules | Jiang Qilin | Done |
| 4 | Exposed SQL persistence and database factory | Jiang Qilin | Done |
| 5 | Ktor REST routes, content negotiation and status pages | Zhu Hengan | Done |
| 6 | Command line client with graceful degradation | Zhu Hengan | Done |
| 7 | Unit, integration, contract and client tests | Jiang Qilin | Done |
| 8 | Docker, compose and GitHub Actions CI/CD | Jiang Bowen | Done |
| 9 | Performance probe and result analysis | Zhu Hengan | Done |
| 10 | Release, versioning and final report | Jiang Bowen | Done |

## Owner summary

| Member | Role | Responsibility |
|---|---|---|
| Jiang Bowen | Team lead | Architecture, build system, CI/CD, release and report |
| Jiang Qilin | Member | Shared model, persistence, service logic and test suite |
| Zhu Hengan | Member | REST API, command line client and performance testing |
