# AgentGo Backend Contribution Guide

This file defines the repository-specific instructions for working on AgentGo Backend.

## Project overview

AgentGo Backend is a Kotlin, Gradle, Spring MVC, and Spring Boot 4 multi-module project.
The project uses Java 25 LTS, Kotlin 2.3.x, and Gradle 9.1+.

All project and dependency versions are managed in the root `build.gradle.kts`. Do not add
module-local version literals when a version is already defined there.

## Module responsibilities

- `agentgo-app`: Executable Spring Boot web service. It owns HTTP endpoints, Actuator,
  Springdoc OpenAPI, persistence integration, metrics, tracing, and application wiring.
- `agentgo-app-modules`: Group of composable application capability starters consumed by
  `agentgo-app`.
- `agentgo-app-modules:agentgo-web-starter`: Web MVC and Springdoc OpenAPI capabilities.
- `agentgo-app-modules:agentgo-observability-starter`: Actuator, metrics, and tracing capabilities.
- `agentgo-app-modules:agentgo-persistence-starter`: JPA and PostgreSQL capabilities.
- `agentgo-app-modules:agentgo-ai-starter`: AgentGo core workflow capabilities. Spring AI is not wired in yet.
- `agentgo-app-modules:agentgo-app-auth`: Authentik OIDC login, session, and profile capabilities.
- `agentgo-app-modules:agentgo-app-file`: Workspace and avatar file metadata with MinIO storage.
- `agentgo-app-modules:agentgo-app-models`: Authenticated user-owned AI model configuration CRUD.
- `agentgo-app-modules:agentgo-app-mcp-servers`: Authenticated user-owned MCP Streamable HTTP server CRUD and probe.
- `agentgo-app-modules:agentgo-app-database-connections`: Authenticated user-owned database connections for PostgreSQL, MySQL, MongoDB, and Elasticsearch. Each engine has its own connection client. Passwords are write-only. Draft and saved connection tests are supported.
- `agentgo-app-modules:agentgo-app-a2a`: Authenticated user-owned A2A sub-agent CRUD. The description vector is a deterministic feature hash recomputed when the description changes.
- `agentgo-app-modules:agentgo-app-settings`: Per-user system settings that configure AgentGo clients.
- `agentgo-app-modules:agentgo-app-cli`: Authenticated one-shot CLI / shell execution for the SPA console. A fixed worker pool (default 10) is created at startup; each request borrows one worker. Scripts are checked by a command allow/deny policy (`agentgo.cli.allowed-commands` / `denied-commands`, shell operators blocked by default) before start. Durable audit rows live in `tbl_cli_execution`.
- `agentgo-app-modules:agentgo-app-events`: Global system event log. Authenticated clients can create, read, update, and delete events. Retention keeps only the newest 1,000 events from the last three months. Business modules record durable mutations with `@RecordSystemEvent` (or `SystemEventRecorder`) using `SystemEventDomains` constants.
- `agentgo-cli`: Executable Spring Shell command-line application for the `agentgo ...`
  command family.
- `agentgo-commons`: Shared utility types, helpers, and the standardized HTTP, pagination, and SSE response DTOs.
- `agentgo-core`: AI workflow and orchestration components, including LangGraph4j integration.
- `agentgo-dto`: Cross-module business data transfer objects and protocol models. DTOs shared
  between modules belong here, except for the standardized HTTP, pagination, and SSE response DTOs.
- `agentgo-dto:agentgo-dto-models`: Request and response DTOs for user-owned model management.
- `agentgo-dto:agentgo-dto-mcp`: Request and response DTOs for user-owned MCP Streamable HTTP servers.
- `agentgo-dto:agentgo-dto-database-connections`: Request and response DTOs for user-owned database connections.
- `agentgo-dto:agentgo-dto-a2a`: Request and response DTOs for user-owned A2A sub-agents.
- `agentgo-dto:agentgo-dto-settings`: Request and response DTOs for per-user system settings.
- `agentgo-dto:agentgo-dto-cli`: Request and response DTOs for CLI execution.
- `agentgo-dto:agentgo-dto-events`: Request and response DTOs for the global system event log.
- `agentgo-springboot-starter`: Reusable Spring Boot auto-configuration, foundational beans,
  and shared infrastructure configuration.
- `db-migration`: Versioned Flyway SQL migrations loaded by `agentgo-app` at startup.

Keep dependencies flowing toward shared modules. `agentgo-app` should compose capabilities
through `agentgo-app-modules` rather than declaring their infrastructure dependencies directly.
Avoid introducing application-specific dependencies into `agentgo-dto` or `agentgo-commons`.

## Build and test

The repository uses JDK 25 and Gradle 9.1 or newer. Gradle 9.0.0 cannot run on JDK 25; its
maximum Gradle JVM is 24. Do not point the IDE Gradle JVM at Java 24 to work around that.
Keep the checked-in wrapper on a release that can run on JDK 25. The wrapper is currently
Gradle 9.8.1. CI uses this wrapper through `gradle/actions/setup-gradle`.

```bash
./gradlew test koverVerify
./gradlew build

# Or, when the local wrapper is unavailable:
gradle test koverVerify
gradle build
```

The build must maintain at least 85% code coverage. Every module test must use the JUnit
Platform and should cover new behavior and public protocol changes.

### Unit testing (Controller / Service / DAO)

For each capability that exposes HTTP APIs and persistence, write **separate, detailed unit
tests for all three layers**. Do not collapse controller, service, and data-access coverage
into a single mixed test class.

| Layer | Typical type under test | Test style | What to cover |
| --- | --- | --- | --- |
| **Controller** | `XxxController`, exception handlers that map domain errors to HTTP envelopes | Pure unit tests: mock the service (and shared helpers such as `AgentGoMessages`); assert response codes, `responseType`, localized `message`, HTTP status, and that the service is invoked with the expected arguments | Success envelopes for create/get/list/update; delete status (for example `204`); i18n message selection via `LocaleContextHolder`; exception-handler mapping to `CommonHttpResponse` |
| **Service** | `XxxServiceImpl` | Pure unit tests: mock repositories, mappers, and collaborators; authenticate through `SecurityContextHolder` when ownership or principal is required | Happy paths; duplicate/conflict rules; not-found; empty-vs-non-empty delete guards; unauthenticated/unauthorized paths; verify persistence side effects with Mockito (`save` / `delete` called or never called) |
| **DAO / data access** | Spring Data `XxxRepository` (and any dedicated DAO wrappers) | Slice tests such as `@DataJpaTest` with an embedded database (H2 in PostgreSQL mode is acceptable for repository unit tests); import JPA auditing config when entities use audit fields; disable Flyway in the test profile and use `ddl-auto=create-drop` for the slice only | Query methods used by the service (`findBy…`, `existsBy…`, ordering); owner scoping; unique-name checks that ignore the current id; save/audit field population; delete removes the row |

Rules:

- Place tests next to the production package under `src/test/kotlin` (for example
  `…/controller/XxxControllerTest`, `…/service/impl/XxxServiceImplTest`,
  `…/repository/XxxRepositoryTest`).
- Controllers must not be tested by calling repositories; services must not be tested through
  the HTTP stack; repository tests must not mock away the persistence queries under test.
- When a new endpoint, business rule, or repository query is added or changed, update the
  matching layer’s tests in the same change set.
- Shared starter handlers (validation, i18n) keep their own focused unit tests in
  `agentgo-springboot-starter` (or the owning module); do not duplicate those assertions inside
  every feature controller test.

#### Kotlin test method names

Define every unit test method name with Kotlin **backtick identifiers** so the name reads as a
short English sentence describing the behavior. Prefer this form over camelCase method names:

```kotlin
@Test
fun `create wraps service result with created response code and english message`() { … }

@Test
fun `create rejects duplicate workspace name for same owner`() { … }

@Test
fun `findByIdAndOwnerUserId returns only matching owner row`() { … }
```

Do not use vague names such as `test1`, `works`, or bare camelCase like `createsWorkspace`.
Keep names stable and specific to the assertion; one primary behavior per test method.

The build publishes exactly two executable Spring Boot Jars:

- `agentgo-app/build/libs/agentgo-app-*.jar`
- `agentgo-cli/build/libs/agentgo-cli-*.jar`

The commons, core, DTO, and starter modules are internal library modules and must not be
published as standalone release artifacts.

### Environments (dev / local / test)

Follow the workspace `AGENTS.md` promotion order: **dev → local → git/PR → test**.

| Env | How to run | Health / UI checks |
| --- | --- | --- |
| **dev** | Infra: `cd local-deployment && docker compose up -d` (no `--profile local`). App: copy `.bootRun.env.example` → `.bootRun.env`, then `./gradlew :agentgo-app:bootRun`. UI: Vite `:5173` with backend `http://localhost:8080`. | `curl http://localhost:8080/actuator/health` |
| **local** | `cd local-deployment && cp .env.example .env` then `docker compose --profile local up --build -d` (UI `:20080`, app `:20082`). | `curl http://localhost:20082/actuator/health` and open `http://localhost:20080` |
| **test** | GitHub Actions **Deployment TEST** (`workflow_dispatch` on `release/*`) SSHs to the TEST host and updates `$DEPLOY_PATH` Compose. Gateway `:28080` (`/ui`, `/backend`). | Verify login/logout on `http://{DEPLOY_HOST}:28080/ui` |

`local-deployment/docker-compose.yml` always can start shared infra (AgentGo Postgres `:5433`, Authentik `:9000`, MinIO). Services `agentgo-app`, `agentgo-ui`, and `authentik-oidc` require `--profile local`. Authentik uses its own PostgreSQL volume and must not reuse the AgentGo application database. Local Compose routes server-side OIDC token/JWKS through `authentik-oidc` so ID token `iss` is `http://localhost:9000/...` and RP-initiated logout `id_token_hint` validates.

Database schema changes must go through versioned Flyway migrations in `db-migration`; keep
`SPRING_JPA_HIBERNATE_DDL_AUTO=validate` in all environments. Keep Authentik credentials, client
secrets, SMTP settings, and generated data in the ignored `.env` / `.bootRun.env` and Docker volumes.
Do not copy credentials or data from other deployment repositories. Never commit `.env` or `.bootRun.env`.

Use `docker compose --profile local logs -f agentgo-app` when diagnosing local startup failures. Stop with
`docker compose --profile local down`; use `docker compose down -v` only when removing local database
data is intentional.

## Coding conventions

- Use Kotlin for new application and library code.
- Use constructor injection for Spring dependencies.
- Record durable business mutations in the global system-event log from the **backend
  service layer**, never from the UI:
  - Prefer `@RecordSystemEvent` on mutating application-service methods
    (`create` / `update` / `delete` and equivalent writes). Do not annotate pure reads,
    probes, renders, or `SystemEventService` itself.
  - Set `domain` to a `SystemEventDomains` constant. Add a new constant when a capability
    starts recording; do not invent ad-hoc domain strings in call sites.
  - Use a short past-tense `name` (for example `Model created`). Put durable identifiers
    in `comment` with `#{…}` SpEL templates (`#result`, named parameters, `#error` when
    `recordOnFailure = true`).
  - Leave `operator` blank so the authenticated principal is stored, unless the business
    actor differs from the caller.
  - Recording is fail-open: a monitoring write must not change the business outcome. When
    an annotation cannot express the control flow, inject `SystemEventRecorder` and call
    `record(...)` explicitly after the successful unit of work.
- Use programmatic transactions. Service implementations must open each transaction with
  `TransactionTemplate` or `PlatformTransactionManager` at the call site that owns the unit
  of work. Do not use declarative transactions: no `@Transactional` on classes or methods,
  including `readOnly`, `rollbackFor`, and other attributes. Set propagation and the
  read-only flag in that programmatic boundary so the transaction stays visible next to the
  work it covers. When editing a service that still uses `@Transactional`, convert that
  service in the same change.
- Define every thread pool explicitly. Do not submit work to `ForkJoinPool.commonPool()`,
  an unnamed `Executors` factory, `@Async` without an executor name, or a framework default
  task executor. Register each pool as a Spring bean in the owning module's `config`
  package. Give it a thread-name prefix that identifies the module and purpose, such as
  `agentgo-file-upload-`. Set the pool size, queue capacity, and rejection policy on that
  bean; do not leave them to framework defaults.
- Follow the official Kotlin coding conventions: use four-space indentation, `PascalCase`
  for classes and interfaces, `camelCase` for functions, properties, and parameters, and
  `UPPER_SNAKE_CASE` only for true compile-time constants. Prefer immutable `val` values,
  expression bodies where they improve readability, null-safe Kotlin types instead of
  platform-type workarounds, and standard-library collection operations over avoidable
  mutable state. Keep functions small and single-purpose, avoid unnecessary `!!`, and use
  sealed types or explicit result types when a finite state or failure model must be
  represented.
- Keep Kotlin imports explicit and organized by IDE/Kotlin formatter defaults. Do not use
  wildcard imports. Add KDoc to public classes, interfaces, functions, and properties when
  their behavior or contract is not self-evident; use `@param`, `@return`, and `@throws`
  where they add useful contract information.
- Keep exactly one top-level Kotlin declaration per source file. Each `class`, `data class`,
  `sealed class`, `enum class`, `interface`, `object`, and `typealias` must have its own file
  named after the declaration, including test declarations where practical.
- Keep Spring components focused and use constructor injection. Prefer data classes for
  immutable value objects and request/response models, and do not expose mutable collections
  from public APIs unless mutation is part of the contract.
- Every module below `agentgo-app-modules` must be named `agentgo-app-<module-name>` using
  lowercase kebab-case. The Gradle project path, module directory, and published artifact
  name must follow the same convention.
- Organize HTTP capabilities with an explicit Controller, Service, and Repository structure:
  - Each `XxxController` must have a matching `XxxControllerApiDoc` interface under the
    sibling `controller.apidoc` package. The API-doc
    type is an interface implemented by the controller and contains the Springdoc/Swagger
    contract, including tags, endpoint summaries/descriptions, parameters, request and
    response schemas, and relevant HTTP responses. Keep endpoint mappings and business logic
    out of the API-doc interface.
  - Each service must be declared as an `XxxService` interface and implemented by exactly
    one `XxxServiceImpl` class unless a deliberate alternative is documented. Put the
    service contract and usage expectations in KDoc on the interface; keep orchestration and
    business rules in the implementation rather than in controllers or repositories.
  - Repositories must be responsible for persistence access only. Controllers must delegate
    to services and must not access repositories directly.
  - Cover Controller, Service, and Repository (DAO) with separate detailed unit tests, and
    name each test method with Kotlin backtick sentence names. See
    [Unit testing (Controller / Service / DAO)](#unit-testing-controller--service--dao).
- Keep Spring configuration classes in a module's `config` package and configuration-properties
  classes in its sibling `properties` package. Do not place `XxxProperties` beside `XxxConfig`.
- `agentgo-dto` is organized into focused DTO modules. Define request, business response, and
  protocol data models there when they cross module boundaries. Every externally visible DTO
  field and model must have a useful Swagger/OpenAPI description (for example with `@Schema`),
  including requiredness, format, examples, and allowed values where applicable. DTOs must remain
  free of Spring service logic and persistence annotations.
- PostgreSQL is the database of record. For each persisted model, define the JPA `Entity`
  first, then define its repository interface. A repository must extend all of
  `JpaRepository<Entity, Id>`, `JpaSpecificationExecutor<Entity>`, and
  `QueryByExampleExecutor<Entity>` as appropriate for the entity. Keep entity mappings,
  identifiers, nullability, indexes, and column constraints aligned with the corresponding
  Flyway migration; use `ddl-auto=validate` and never rely on Hibernate to create or update
  production schema.
- Every JPA entity must contain `creator`, `createdAt`, `updatedAt`, and `updatedBy` audit
  fields. Use Spring Data JPA auditing (`@CreatedBy`, `@CreatedDate`, `@LastModifiedDate`,
  and `@LastModifiedBy`) with a configured `AuditorAware`; do not manage these timestamps
  manually in entity lifecycle callbacks.
- `agentgo-commons` provides shared data formats, value objects, exceptions, general utilities,
  and the standard transport response contracts. Keep these types framework-agnostic where
  possible; do not place application controllers, Spring configuration, or persistence entities
  there. Maintain the shared code-to-exception registry in Commons when adding a new externally
  visible error code; error codes must be stable and must not be silently reused.
- `agentgo-springboot-starter` provides shared Spring Boot infrastructure and foundational
  auto-configuration. It must expose common beans such as the project `ObjectMapper`, define
  `LogAspect` to log controller/service input and output parameters with appropriate
  redaction and without leaking secrets, and provide the Springdoc OpenAPI integration used
  by the application. Keep starter configuration reusable and avoid application-specific
  business logic in this module.
- Keep DTOs stable, serialization-friendly, and free of Spring or persistence concerns.
- All HTTP responses must use `com.agentgo.commons.dto.http.response.CommonHttpResponse<T>`,
  all SSE events must use `com.agentgo.commons.dto.http.response.CommonEventResponse<E>`, and
  all paginated responses must use `com.agentgo.commons.dto.http.response.PageResponse<T>`.
  Paginated query inputs must use `com.agentgo.commons.dto.http.request.PageRequest`, with
  `page` starting at one and `SortOrder` limited to `ASC` or `DESC`. Do not introduce
  alternative HTTP response envelopes, SSE event payloads, pagination request/response DTOs,
  or sorting-direction enums.
- In `CommonHttpResponse`, `code` is a stable integer system or business code (for example,
  `2001`), never an HTTP status code. `responseType` is its corresponding stable string code
  (for example, `FILE-001`). Set HTTP status through the HTTP response status line; use `error`
  for the corresponding
  `ErrorResponseCodeRegistry` description when `success` is `false`.
- Register every code in the appropriate `dto.http.response.status.success` or
  `dto.http.response.status.error` `XxxResponseCodeRegistry` before using it in a response.
  Use `BaseResponseCodeRegistry.SUCCESS` only when no distinct successful business state needs
  to be exposed.
- Keep response-code metadata under `com.agentgo.commons.dto.http.response.status`. Place
  successful outcomes in its `success` package and failures in its `error` package. Split code
  definitions by business domain into `XxxResponseCodeRegistry` types (for example,
  `FileResponseCodeRegistry` and `AuthResponseCodeRegistry`); do not add unrelated codes to a
  base or aggregate registry. `ErrorResponseCodeRegistry` may aggregate error registries only
  for lookup and must not define domain-specific codes itself. Each registered code must define
  its meaning, category, and safe example message through `ResponseCodeDescription`.
- Maintain the canonical integer `code` to string `responseType` correspondence in
  `ResponseCodeRegistry.responseTypesByCode`. Every entry must resolve to a registered domain
  response type and must never be reused for a different outcome.
- For a dedicated module exception class with one fixed error status, register its
  `ExceptionClass → (code, responseType)` mapping with
  `ExceptionResponseCodeRegistry.register(...)` during module initialization. The registry
  rejects unregistered or mismatched Code pairs. Exceptions that intentionally carry different
  statuses per instance must expose their registered `code` and `responseType` explicitly.
- Use Actuator for health and operational endpoints; do not add a custom health controller.
- Keep application capability dependencies in `agentgo-app-modules`; `agentgo-app` should
  compose those starters rather than re-declaring their infrastructure dependencies.
- Add database changes only as new Flyway migrations under
  `db-migration/src/main/resources/db/migration/` using `V<version>__<description>.sql`.
- Never edit a migration that has been applied to a shared environment; create a new version.
- Document externally visible API changes in `README.md` and `CHANGELOG.md` when appropriate.
- Never commit secrets, credentials, tokens, private keys, or production data.
- Keep changes focused and preserve unrelated user work.

## Version and dependency changes

When adding or upgrading a dependency:

1. Define or update its version in the root `build.gradle.kts`.
2. Use versionless dependency declarations in module build files when dependency management
   provides the version.
3. Update documentation or `CHANGELOG.md` if the change affects users or release artifacts.
4. Run tests, coverage verification, and the full build.

## Git and pull request workflow

The intended flow is:

```text
main -> release/* -> feature/* or fix/* -> PR -> release/* -> PR -> main
```

- `main` and `release/*` are protected and must not receive direct commits.
- Pull requests must pass Merge CI, Commit Review, Dependency Review, and Review Policy.
- Pull requests created by the repository owner may pass Review Policy automatically.
- Pull requests created by other contributors require an approval from a reviewer other than
  the author.
- Use the repository PR template and complete every applicable section.
- Use the issue templates for bug reports and feature requests.
- Keep the PR description in English and document release impact and validation results.

Commit messages must use the format:

```text
<emoji><type>: <message>
```

Each commit must change fewer than 300 lines. Examples:

```text
✨feat: add agent workflow endpoint
🐛fix: handle missing request identifier
📝docs: update release instructions
```

## Security and quality

Security-sensitive changes require extra care and must not weaken repository protections.
The repository uses security advisories, secret scanning, dependency review, CodeQL, and
private vulnerability reporting. Report vulnerabilities through the repository security
advisory process rather than opening a public issue.

Before handoff, verify:

- `git diff --check` passes.
- Tests and `koverVerify` pass.
- `gradle build` succeeds.
- Only the two intended executable Jars are release artifacts.
- Documentation and changelog entries are updated when required.
- The working tree contains only intentional changes.

## Branch governance and AgentGo Project

All branch planning uses [AgentGo GitHub Project #2](https://github.com/users/Martin-WMM/projects/2).
This repository is linked to that shared Project; do not create a separate planning board.

```text
main -> release/<name> -> feature/<issue-number>-<name> or fix/<issue-number>-<name>
     feature/fix -> PR -> their source release/<name> -> PR -> main
main -> hotfix/<issue-number>-<name> -> PR -> main
```

- Create `release/*` and `hotfix/*` from an up-to-date `origin/main`.
- Create `feature/*` and `fix/*` from the intended, up-to-date `origin/release/*`, never directly from `main`.
- A PR into `release/*` must come from `feature/*` or `fix/*` created for that release.
- A PR into `main` must come from `release/*` or `hotfix/*`; feature/fix branches cannot target `main`.
- `main` and every `release/*` prohibit deletion, force pushes, and direct pushes. Change them only through PRs with all required checks passing.
- Retain `release/*` permanently, including after promotion to `main`. Never remove or bypass their deletion protection for cleanup.
- Disable repository-wide automatic head-branch deletion. Cleanup may delete only merged `feature/*`, `fix/*`, and `hotfix/*`.
- After merging a hotfix to `main`, synchronize active release branches through a project-tracked `fix/*` PR based on each affected release; do not push synchronization commits directly.

Before creating any release, feature, fix, or hotfix branch:

1. Create a repository Issue with context, expected outcome, acceptance criteria, and labels.
2. Add it to AgentGo Project #2 and set `Branch`, `Source branch`, `Target branch`, and `Status`.
3. For a release, record `Source branch = main` and `Target branch = main`; for feature/fix, record the same source and target release; for hotfix, record `main` as both.
4. Set `Status = In Progress` when work starts. Create the branch only after verifying Project membership with the authenticated GitHub CLI.
5. Add every associated PR to the same Project, populate its branch fields, and link the Issue using `Closes #<number>`.
6. Set the Issue and PR items to `Done` only when their acceptance criteria are met; retain release planning items and branches.

Each PR body must include the following machine-readable lines in addition to the repository template:

```text
Closes #<issue-number>
Project: https://github.com/users/Martin-WMM/projects/2
Source branch: <main-or-release/name>
```

The required `Branch flow policy` check validates permitted source/target branch types, issue naming and links, the declared source branch, and Git ancestry. Git does not record which checkout command created a branch; agents must verify the Project's source-branch field before creation. The PR check validates the Project declaration; actual Project membership and item fields must be verified with `gh project` during planning and review. Do not claim that a URL alone proves membership.

Use `gh project item-add 2 --owner Martin-WMM --url <issue-or-pr-url>` and `gh project item-edit` to manage items. GitHub Actions' repository token does not provide user-Project automation permissions; never copy an interactive login credential into Actions secrets. Automated Project membership checks require a separately provisioned Projects credential.
