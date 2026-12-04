# Repository Guidelines

## Project Structure & Module Organization

This repository contains a Java 21 Spring Boot service in `taskmanager/`. Maven configuration and wrapper scripts are in that directory (`pom.xml`, `mvnw`, `mvnw.cmd`). Application code lives under `src/main/java/com/paragcode/taskmanager/`, grouped by responsibility: `controller/` for HTTP endpoints, `service/` for business logic, `repository/` for persistence, `model/` for entities and request/response types, and `error/` for API error handling. Database initialization is in `src/main/resources/schema.sql`; application settings are in `application.properties`. There is currently no `src/test` tree.

## Build, Test, and Development Commands

Run commands from `taskmanager/`:

- `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`) starts the service locally.
- `./mvnw clean package` compiles the code and builds the deployable JAR.
- `./mvnw test` runs the Maven test phase; add tests under `src/test/java` as the suite grows.

The configured datasource expects MySQL at `localhost:3306`, with a `fleet_tracker` database. Create/configure that database and override datasource credentials locally before startup if needed; do not commit secrets.

## Coding Style & Naming Conventions

Follow the existing Java style: tab-indented blocks, four-space continuation alignment, package names in lowercase, and one public type per file. Use `UpperCamelCase` for classes and records, `lowerCamelCase` for methods and fields, and descriptive suffixes such as `Controller`, `Service`, `Repository`, `Request`, and `Response` to match neighboring code. Keep HTTP concerns in controllers and persistence access in repositories. No formatter or linter is currently configured.

## Testing Guidelines

Use the Maven test lifecycle and place tests in the matching package under `src/test/java`. Name test classes `*Test` and cover service behavior, validation, and controller error responses. The POM currently includes JUnit; add Spring test dependencies when integration tests need the application context. No coverage threshold is configured.

## Commit & Pull Request Guidelines

Recent commits use short, imperative, lowercase summaries (for example, `add files for taskmanager`). Keep commits focused and describe the change in a concise imperative subject. Pull requests should explain the behavior change, list validation performed (such as `./mvnw test`), link relevant issues, and include request/response examples or screenshots when they clarify an API or UI change.

## Security & Configuration Tips

Keep database credentials and environment-specific values out of committed files. The schema is initialized from `schema.sql`, while Hibernate validates the mapped schema at startup, so update both deliberately when changing persistence structures.

## Code Review Rules

Review the changed code and the nearby call paths, configuration, and tests needed to understand its behavior. Report actionable defects, not style preferences. For each finding, give a priority (`P1`–`P3`), the exact file and line, the condition that triggers it, its user or operational impact, and a concrete fix. Do not report speculative issues as confirmed; state when behavior could not be verified.

- **API and validation:** Check required and optional request values, defaults, ranges, date boundaries, status codes, and the structured error handler. For telemetry, verify coordinate bounds, timestamp defaults, and pagination behavior.
- **Persistence:** Check entity/schema alignment, duplicate registration handling, transaction boundaries on multi-step writes, query ordering, indexes, and avoidable N+1 queries.
- **Security and privacy:** Flag committed secrets, unsafe configuration, missing input validation, and logging of credentials or sensitive vehicle, shipment, or location data.
- **Reliability:** Check exception handling, null paths, pagination limits, and shared mutable state or unsafe concurrency.
- **Tests and evidence:** Look for regression coverage for changed behavior, especially validation and error paths. State which checks were run and their result; never imply tests were run when they were not. Report missing tests when their absence leaves a material behavior unverified.
