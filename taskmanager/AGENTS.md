# AGENTS.md

## Build & Test Commands
- Run tests: `./mvnw test` (or `npm test`)
- Build project: `./mvnw clean verify`

## Code Review Rules
When reviewing pull requests or local diffs, strictly flag the following:
- **Security & Secrets:** Flag any hardcoded API keys, tokens, credentials, or unvalidated user inputs.
- **Database & Transactions:** Check for missing `@Transactional` boundaries on multi-step writes, N+1 query patterns, and unindexed lookups.
- **Error Handling:** Flag swallowed exceptions (empty `catch` blocks) and ensure REST endpoints return proper HTTP status codes instead of raw stack traces.
- **Concurrency:** Check for shared mutable state or unsafe thread usage.
- **Tests:** Flag new business logic or bug fixes that do not include corresponding unit or integration tests.
