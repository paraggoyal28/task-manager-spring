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
