# Trellis

Canonical guide for every agent (Claude Code, Cursor, Codex, ...) and for humans. `CLAUDE.md` only
imports this file. Module rules live in the module's own `AGENTS.md` and are not repeated here.

## What this repo is

`trellis-backend` is the Java backend of **Trellis**, a reusable source base modelled on DataHub's
engineering standards. It holds **no business domain**: only the platform skeleton and one tiny sample
module (`notification`) that shows every layer end to end. Products are generated from it; the token
`trellis` / `io.trellis` / `TRELLIS_` is what the future `init` script renames.

It also owns the pieces the other two repos depend on: the **contracts** (event JSON Schemas, the
exported OpenAPI document, published as client packages) and the **local stack**
(compose, dev CLI).

## Sibling repos (decision T21)

| Repo | What | Depends on this one through |
| --- | --- | --- |
| `trellis-web` | Next.js frontend, also the BFF | the published npm contract package |
| `trellis-ai` | Python: RAG, Kafka workers, SDK, CLI | the published PyPI contract package, and the events this backend emits |

## Repo map

| Path | What |
| --- | --- |
| `trellis-common/` | plain Java, no Spring: error model, context, ids, paging, AOP annotations |
| `trellis-platform/` | Spring infrastructure; outbox/inbox and transports; the HTTP edge |
| `trellis-identity/` | native accounts and sessions, roles and grants; Keycloak is provider two |
| `trellis-notification/` | the sample business module - copy it to start a real one |
| `trellis-learning-content/` | `course`, `lesson`, `authoring`, `publishing` (decision T26) |
| `trellis-assessment/` | question banks, questions, exams; attempts and grading later ([ADR 0015](docs/adr/0015-assessment-module.md)) |
| `trellis-classroom/` | classes, invite codes and rosters ([ADR 0020](docs/adr/0020-classroom-module.md)) |
| `trellis-app/` | the deployable: assembly, configuration, every Liquibase changeset |
| `contracts/` | event schemas, OpenAPI (`docs/architecture/contracts.md`) |
| `build-logic/`, `.github/workflows/` | images, local stack, CI (`docs/architecture/delivery.md`) |
| `docs/`, `.agent-skills/`, `.claude/` | ADRs, guides, `docs/how/breaking-changes.md`; skills; Claude settings |

Module dependencies and what each owns: [module map](docs/architecture/backend.md#13-module-map).

Directory names match the Gradle project name (decision T25), so
`trellis-platform/` is `:trellis-platform`. Tool versions are pinned in `mise.toml`.

CI installs tools from `mise.toml` and package manifests; do not duplicate runtime/tool versions in
workflow YAML. Pin action dependencies by full SHA and let Dependabot maintain those pins.

## Database engineering skills

Read the matching skill before designing, implementing or reviewing a persistence change.
Combine skills when the task crosses boundaries.

| Activate when the task involves | Skill |
| --- | --- |
| Aggregate ownership, access patterns, constraints or Liquibase changes | [Database design](.agent-skills/skills/database-design/SKILL.md) |
| Slow queries, query plans, indexes, scoped joins or stable cursor pagination | [Database query optimization](.agent-skills/skills/database-query-optimization/SKILL.md) |
| Concurrent writes, stale revisions, transaction retries, idempotency or outbox/inbox delivery | [Database consistency](.agent-skills/skills/database-consistency/SKILL.md) |
| Measured contention, retention, partitioning, projections or selective Redis caching | [Database scalability](.agent-skills/skills/database-scalability/SKILL.md) |

PostgreSQL owns durable state. REST is the API transport ([ADR 0017](docs/adr/0017-rest-only.md)), with one
WebSocket for live challenges ([ADR 0023](docs/adr/0023-websocket-live-challenges.md)); controllers call authorized application services. Follow the [transport policy](docs/architecture/backend.md), the
persistence ADR and the testing policy below when applying these skills.

## Essential commands

Renaming a module, or finding which tool generates a file in any of the three repos: read
`docs/guide/rename-module.md` before searching the code.
Adding a business module: `docs/guide/new-module.md`. Using `trellis-common` (annotations,
utilities, where new shared code goes): `docs/guide/trellis-common.md`. How the three repos talk to
each other: `docs/architecture/cross-repo.md`.

Full run guide for all three repos: `docs/guide/running.md`.

The short version (more under "Commands" below):

```bash
./gradlew build                      # compile, test, ArchUnit, contract check
./gradlew spotlessApply              # format Java and Kotlin DSL
build-logic/scripts/dev/trellis-dev.sh up --profile full
./gradlew :trellis-app:bootRun       # API on :8080, actuator on :8081
```

## Task plans and impact indexes

Repository plans live only under `docs/tasks/<JIRA-KEY>/`; `docs/plan/` and placeholder task keys
are not allowed. Before writing a plan, resolve the existing Jira key and exact ticket title. Do not
invent a key or create a Jira issue unless the owner authorized that external change.

Every task folder has a `README.md` headed `<JIRA-KEY> — <exact Jira title>`. It is the task's
impact index and must contain the Jira link, current Jira/repository status, and a table covering
each plan or review document, its purpose/status, affected modules or contracts, and relevant commit
SHAs. When a plan changes, update its task README in the same change; record superseded documents
instead of leaving two apparently current plans.

Start later task sessions with the README and the indexed documents, using affected-area terms to
find the relevant task before scanning source. The index scopes investigation; implementation and
review still verify the current code and contracts rather than treating an old plan as executable
truth. Follow the [task planning skill](.agent-skills/task-planning/SKILL.md) when creating, moving,
splitting or updating a plan.

## Code standards (all languages)

- **Comments explain why**: an external constraint, a warning, a reference. Never restate the code.
  - Bad: `// increment retry count`
  - Good: `// The proxy drops idle sockets at 60 s, so retry once before surfacing the error.`
- **No magic string or number literals** for domain values, codes, statuses, header names, storage keys.
  Put them in a named constant or enum owned by the module. Exempt: log text, test fixtures, and the path
  on a controller's own mapping annotation - there the literal *is* the declaration, and lifting it into a
  constant only moves the route one indirection away from the method that serves it.
- **Type everything.** No raw types, no unchecked casts; a value object beats a bare `String`.
- **Generated files are never hand-edited.** Change the source (schema, contract, script) and regenerate.
  Generated output carries a header saying so.
- Validation and authorization live below the API layer; a hidden button is never authorization.

## Testing policy (decision T5)

- Always maintain platform guardrails, contract/shared-vector conformance and the reference flow
  (`NotificationFlowTest`). Maintain feature suites already authorized by the owner, including identity,
  course authorization and security remediation tests.
- **Backend changes carry feature tests for the business rules they add or change**, above all
  permissions, data isolation, disclosure and money or spend limits (decided by the owner, 27 December
  2026).
- When tests are written: a test must be able to catch a real regression. Do not test framework
  behaviour, exact error message wording, or that an annotation exists.

## Commits and PRs

- One Jira task owns a branch. Name it `<type>/<JIRA-KEY>-<short-slug>` (for example,
  `feat/TL-123-question-variant-pilot`). After creating or first pushing the branch, comment on the
  Jira task with the repository and exact branch name/URL; add the PR to the same task when it exists.
  Do not rename a shared branch or write Jira without the authority supplied by the owner/current task.
- Conventional Commits: `type(scope): description` (`feat(notification): add archive endpoint`).
  Types: `feat`, `fix`, `refactor`, `perf`, `docs`, `test`, `build`, `ci`, `chore`.
- Breaking changes: `!` after the type and an entry in `docs/how/breaking-changes.md`, written for
  someone who does not read code.
- When asked to commit by phases, group final production code and its regression tests by coherent
  behavior. Fold review fixes into the corresponding unpublished phase instead of accumulating
  formatting, fixup and replacement-test commits. Check phase dependencies and verify checkpoints.
- Rewrite history only within the owner's authorized scope. Before consolidating commits, inspect
  the remote boundary and preserve history plus tracked/untracked work in a verified backup outside
  the branch. Compare the final source tree, check a clean worktree, and report the new commit list.
  Preserve concurrent user edits. A local history rewrite does not authorize a force push.
- **Never use `--no-verify`.** A failing hook is a signal to stop and fix, not to skip. Report it and ask.
  `.claude/hooks/deny-git-no-verify.sh` enforces this for Claude Code.

## Confidentiality

No real customer names, hostnames, database or table names from real systems, or internal ticket IDs
in code, tests, fixtures, comments or commit messages. Use `example.test` domains and neutral sample data.

## Architecture decisions

Recorded as ADRs in `docs/adr/` (template in `0001`). A decision that changes how modules talk to each
other, or a toolchain choice, gets an ADR.

---

# Java rules

Design rationale, diagrams and the pattern catalogue: `docs/architecture/backend.md`.

## Stack

Java 21 (toolchain), Spring Boot 4.0.9 (Spring Framework 7, Jackson 3, Spring Security 7), Gradle 9.9.1 Kotlin
DSL with convention plugins in `build-logic/` and versions in `gradle/libs.versions.toml`, PostgreSQL 17 through Spring Data JPA entities, one per table, with native SQL
(ADR 0004), Liquibase, Kafka (Spring Kafka 4), Micrometer + Prometheus, OpenTelemetry through the
Micrometer bridge, Bucket4j, ArchUnit, Testcontainers, springdoc-openapi
3.0.3 (the 3.0 line is the one built on Boot 4.0), Lombok (compile-time only).

## Commands

Always run with JDK 21 (`export JAVA_HOME=$(/usr/libexec/java_home -v 21)` on macOS; `mise` pins it too).

The only Spring profiles are `dev`, `test` and `prod`. Command list, setup job and ports: [command reference](docs/guide/running.md#10-command-reference).

## Module map

Read [the module map](docs/architecture/backend.md#13-module-map) before adding a dependency between
modules or deciding where platform code goes. The platform registers each concern through
`META-INF/spring/...AutoConfiguration.imports`. Web-only beans stay `@ConditionalOnWebApplication(SERVLET)`
so a setup job or consumer run never instantiates them. Component scanning covers `io.trellis.app` only;
a business module registers a `<Name>Module` auto-configuration that scans its own `application`,
`infrastructure` and `web` packages.

## How big is a business module (decision T26)

A module is **a group of features with one lifecycle**, not one aggregate. Keep business domain, bounded context and feature apart ([table](docs/guide/new-module.md#11-business-domain-bounded-context-feature)).

Thirty use cases do not mean thirty modules. **The default is to add a feature to an existing module**; a new
module needs condition T18 *and* a short ADR answering: what business and data would it own that the current
module should not; what is its public API and who uses it; what actually goes wrong with a plain Java package;
does splitting create a cycle or make one use case span more modules; is the extra build and maintenance cost
worth it. `Course` and `Lesson` share the content lifecycle, so they share a module. Billing is a module
because its invariants, sensitive data, audit duties and payment-provider integration are genuinely different.

## Layering of a business module

A business module is a Gradle module `<name>/` at the repo root (Gradle path `:trellis-<name>`); `trellis-notification` is the reference to copy
(`trellis-notification/README.md`). Every layer has fixed sub-packages (decision T17); a sub-package exists once it
holds a class, and the layer rules are enforced by ArchUnit rather than by marker files:

Where each kind of class goes: [package layout](docs/architecture/backend.md#14-business-module-package-layout)
(read before adding a class to a module).

**A module with more than one feature** inserts one feature level into `domain/` and `application/` only
(`trellis-learning-content` is the example). There is no `persistence/entity` type folder. Do not create
empty policy folders or reorganize unrelated packages just for symmetry.

Multi-word module names use hyphens in the directory and the Gradle path, and no hyphens in the package:
`trellis-learning-content/` is `:trellis-learning-content` and `io.trellis.learningcontent`. **Never nest the
package** (`io.trellis.learning.content`): ArchUnit tells business modules apart by the single segment after
`io.trellis`, so a nested name would be read as part of a `learning` module. The auto-configuration class is
named after the module (`LearningContentModule`), while tables, permissions, audit actions and metrics are
named after the aggregate (`course`, `course:read`, `course.created`).

Use-case classes (decision T16): **one class per use case**, named `<Verb><Noun>UseCase` (`LoginUseCase`,
`PublishNotificationUseCase`, `ListCoursesUseCase`), with a single public `execute` method. They live in
`application/usecase/<capability>/` - `authoring`, `publishing`, `reading`, `authentication`, whatever the
module's capabilities are - so a module with twenty use cases still reads as a handful of groups. These classes
are where `@Transactional` and business AOP annotations live. `@RateLimited` belongs on public controller methods.

A class that several use cases share is a collaborator, not a use case: it goes in `application/support/`, is
named after what it owns (`ActionTokens`, `NotificationLoader`), and never carries the AOP annotations. A single
`<Aggregate>Service`, or one `<Aggregate>Commands` holding every write, is what this rule exists to prevent:
the dependencies of five use cases pile into one constructor and nothing says which method needs which.

Another module is reachable only through its `api/` package. The one exception is `trellis-app`, which assembles
the modules and may inject their `application/port` interfaces directly: do not add a pass-through interface or
query class for it. It still must not touch their `infrastructure`, use cases or domain types (ArchUnit:
`moduleIntegrationsUseOnlyPublicContractsOrAppFacingPorts`).

Rules: `web -> application -> domain`; `infrastructure` implements ports declared in `application/port`; nobody
depends on `web`; `web` never touches repositories, `EntityManager` or the outbox (ArchUnit:
`businessDomainIsFrameworkFree`, `businessApplicationDoesNotDependOnAdapters`, `businessWebStaysThin`,
`nothingDependsOnBusinessWeb`). Controllers never hold logic, never authorize, never open
transactions. Validation of business rules runs in the application layer through `ValidationPipeline`; Bean
Validation on request DTOs is only for shape (and `@NotNull` on view records marks required OpenAPI fields).
Module configuration assembles typed validation pipelines from registered validators. Use cases inject
the ready `ValidationPipeline<Command>` with their other collaborators; they do not accept validator
lists just to construct a pipeline. Keep `trellis-common` validation framework-free.
Application service/helper constructors assign ready collaborators. Build lookup registries and
collection indexes in configuration/factories, not by streaming or grouping inside constructors.

**Reads may skip the domain; the use case tells the flow (ADR 0004 amendment).** A read use case
may go from a query straight to its response when it is read-only, applies no business rule, and
authorization stays in the use case (`@RequiresPermission`, `@Transactional(readOnly = true)`). Writes
still go through the domain.

- The use case reads the flow (validate, query, compose); it does not hold field-by-field mapping.
  Mapping lives in hand-written mapper classes, never MapStruct or any reflection-based mapper, and
  every field is copied explicitly. Each aggregate or capability that returns views has one
  `application/mapper/<Aggregate>Mapper`: a `final` class with a private constructor and static
  `to<Target>(source...)` methods, one per source-to-target pair, no Spring and no state. A mapper
  that needs a collaborator is not a mapper: make that collaborator a `support/` class. Use cases call
  `<Aggregate>Mapper.toXxxView(...)` instead of long `new XxxView(...)` blocks.
- Layering decides where a mapper lives. Entities never leave `infrastructure`, so the adapter turns
  an entity into a view with a package-private `<Aggregate>EntityMapper` next to it in
  `infrastructure/persistence/<cap>/` (`toXxxView(entity)`); the word `RowMapper` stays banned. A
  mapper that composes domain state or views into a response view is the `application/mapper` one. A
  REST response record built from an application type is mapped in `web/rest/mapper/<Aggregate>ResponseMapper`; the `Response` suffix keeps it from sharing a name with the application mapper.
- View and response records are plain data: no static `of`/`from` factories.
- SQL stays in the infrastructure adapter: native, through the entity's Spring Data repository, behind an
  `application/port` `<Aggregate>Queries` interface whose methods return `application/view` records.
- Page and join in the database. Never load every row and page in memory, and never look up related rows
  inside a loop (N+1): fetch them in one query or one batched query. This is the failure of a long
  transaction-script use case that loads all rows, pages in memory and queries related rows per item.
- No catch-all `catch (Exception)` that hides errors; throw a `TrellisException` with an `ErrorCode`. No
  magic numbers or strings (see "No magic strings").

## REST and generated clients (decision T12, [ADR 0017](docs/adr/0017-rest-only.md))

REST (`web/rest`) serves every read, command, integration, worker and ops call. The one exception is the
WebSocket of live challenges ([ADR 0023](docs/adr/0023-websocket-live-challenges.md)); do not add another
transport or use without a new ADR. A screen that needs composed data gets a small REST read, and a
list that needs a value per row gets it from one batched query. Before writing an endpoint, read
[conventions for REST](docs/architecture/backend.md#conventions-for-rest).

- **Contracts** are generated, committed and drift-checked: `./gradlew :trellis-app:exportApiContracts` writes
  `contracts/openapi/openapi.json`; `checkApiContracts` and `checkContractPackages` run in `check`.
  After changing an endpoint: export, run `build-logic/scripts/contracts/generate.sh` (needs uv, node
  and pnpm), and commit sources and generated output together. web and AI
  then update their snapshot or pin ([updating contracts](docs/architecture/contracts.md#updating-contracts)).

## Code standards (Java)

- **Style and naming.** Follow [Java and JUnit conventions](docs/guide/java-testing-conventions.md).
  For requested cleanup, use the [Java refactor skill](.agent-skills/java-refactor/SKILL.md).
  Use explicit imports (never `import x.*;`, static included; `spotlessCheck` fails on one), braces
  and `final` method/constructor parameters. Production locals use
  explicit types; immutable test/fixture locals use Lombok `val`. Never use Java `var`.
  Name private dependencies by responsibility and expose meaningful workflow steps. Preserve
  public contracts, bean names, reflection identifiers and SpEL parameter names during cleanup.
  Apply the configured Google Java Format; avoid manual wrapping that fights the formatter.
  Lay out methods as guard clauses, then named locals, then the main path, with steps separated by
  blank lines; see "Method layout" in the Java and JUnit conventions.
- **Explicit context.** Application-service methods take `RequestContext ctx` as the first parameter.
  Controllers get it as a method argument (resolver); consumers get it from the dispatcher. Never read
  `AmbientRequestContext` in business code.
- **Time** comes from the injected `java.time.Clock` (or `ctx.requestTime()`); `Instant.now()` and friends are
  banned by ArchUnit.
- **Grant targets.** Every user and service, native or external, has a `users` row (`type` `USER` for a
  person, `SERVICE` for an automated program); an external principal's row is created on its first verified
  token (`user_identity`, [ADR 0013](docs/adr/0013-linked-principals.md)). `Actor.id()` is the decimal id of
  that row, parsed in one place (`ActorIds`). A grant, course owner, notification author or learner stores
  that id as a `BIGINT` with no foreign key constraint (ADR 0004): the application validates it. New grants
  require an existing user whose `type` matches the stated `subjectType` plus a registered, existing
  resource scope (global is exactly `(*, *)`, the course scope its canonical decimal Long ID parsed by
  common `EntityIds`); the type is derived from the user on read, never stored on the grant. A null owner
  or author means the system actor and belongs to nobody. Java never imports another module's persistence
  code because a table stores its id. See
  [the operations contract](docs/guide/security-remediation.md#new-grant-target-contract).
- **No inline exception or precondition messages.** The text of an exception, of a `Checks` or
  `Objects.requireNonNull` precondition, and the field label inside it, is not written at the throw
  site. Recurring sentences come from `io.trellis.common.error.CommonMessages` (through the
  framework-free `io.trellis.common.validation.Checks`: `notNull`, `notBlank`, `positive`); anything
  else comes from the module's one catalogue: `io.trellis.<module>.api.error.<Module>Messages` for
  business modules, `<base package>.error.<Module>Messages` for platform modules, common and the app,
  with labels in its nested `Fields`. Dynamic values are format arguments, never concatenated. The
  exception type stays what it was (`NullPointerException`, `IllegalArgumentException`,
  `IllegalStateException`); client-visible `TrellisException` details are built in the module's
  `<Module>Errors` factory. Log text is exempt, as are tests, generated code and the catalogues
  themselves; `MessageGuardrailTest` enforces it.
- **No magic strings.** Header names: `HttpHeaderNames`; MDC keys: `LogKeys`; event headers: `EventHeaders`;
  problem fields/types: `ProblemFields`/`ProblemTypes`; error codes: an `ErrorCode` enum per module;
  permissions: a `@PermissionCatalog` class; event types: constants next to the payload record; the
  configuration root (`trellis.`) tested at runtime: `ConfigKeys`; SQL: a `private static final String` text
  block next to its use. Exempt, because there the literal is the data and a constant would only hide it: a
  properties class naming its own prefix, the key patterns catalogued in `SensitiveProperties`, and the path
  on a controller's mapping annotation.
- **Lombok, sparingly.** It is on every module's annotation-processor path, but it earns its place only
  where a record cannot help: `@Slf4j` for a logger, `@RequiredArgsConstructor` for a Spring bean's final
  dependencies, `@Builder` for a value with many fields, and `val` for immutable test locals.
  Spring integration tests may use `@RequiredArgsConstructor` with
  `@TestConstructor(autowireMode = ALL)` (directly or through a composed annotation).
  Plain data stays a `record`. `@Data` and Lombok `@Value`
  are rejected by `lombok.config`: they decide equality and `toString` for you, which a record does
  deliberately and a mutable entity should not do at all. Lombok is `compileOnly`, so it never reaches the
  runtime classpath, and `lombok.addLombokGeneratedAnnotation` keeps generated members out of coverage.
  It needs JDK 21 - it has broken on newer JDKs.
- **SQL is always native and always visible** (ADR 0004). Every table has one JPA entity in the module that
  owns it, and every statement runs through that entity: a Spring Data repository where every `@Query` is
  `nativeQuery = true`, or `EntityManager.createNativeQuery(sql, XxxEntity.class)` for keyset pages and spliced
  fragments (`GrantScopeSql`). JPQL is not used, so the text in the file is the text the database runs.
  `JdbcClient`, `JdbcTemplate` and hand-written `RowMapper`s are forbidden in `src/main`
  (`PersistenceGuardrailTest`), and a table without an entity fails the same test. The only exception is
  `notification_stats_counter`, owned by the Python notification-stats worker (no Java code touches it).
  Entities live only in `..infrastructure.persistence..` and the platform `..persistence..` packages
  (ArchUnit), carry explicit `@Table(name)` and
  `@Column(name)`, use `@Enumerated(EnumType.STRING)`, and never relate to another aggregate. JSONB goes in as
  `CAST(:x AS jsonb)`. Identifiers that must be spliced (ORDER BY) pass `JdbcSupport.identifier`.
- **Configuration** uses plain classes with Spring field `@Value`; every key appears in the owning
  `config/*.yml` file imported by `application.yml` (or its profile override) as `${TRELLIS_*:default}`
  with a comment, and is classified in `SensitiveProperties`
  (guardrail test). Use typed values and keep defaults in the placeholders. Named conditions (`@ConditionalOnKafkaTransport`) instead of
  repeated `@ConditionalOnProperty` strings.
  Put each `@Value` on its own line immediately above its field, with a blank line between properties.
  Use comma-separated scalar values for list settings so Spring `@Value` can convert them to typed lists.
- **Errors**: throw a `TrellisException` subclass with an `ErrorCode`; never build HTTP responses for errors in
  controllers. New framework exceptions are mapped by adding a `ProblemMapper` bean, never a second
  `@ControllerAdvice`.
- **Async**: inject the `applicationTaskExecutor` (already context-propagating) or wrap your executor with
  `ContextPropagation.wrap`. `CompletableFuture.runAsync/supplyAsync` without an executor is banned.
- javac runs with `-Xlint:all -Werror`; fix warnings, do not suppress them without a comment saying why.

## Transactions and events

JPA identifiers follow [ADR 0004](docs/adr/0004-persistence-jpa.md): generated Long root IDs are null
before repository save; creation returns the saved aggregate. Password shared PKs use explicit
new-state tracking. No UUID identifiers: every key is a Long from a column-owned sequence (ADR 0004); the only persisted UUIDs are the technical event ids (`outbox_event.event_id`, `processed_event.event_id`, envelope `eventId`, UUIDv7): they are consumers' dedupe keys and must never repeat after a reset, so they are a named exception, with correlation ids and `Idempotency-Key`, never a record id. Parse native IDs
with EntityIds; new wire entity IDs are decimal strings (existing audit/role-grant int64 excepted).
Keep sequence increment/allocation at 1 while native defaults share it. Preserve guarded updates.
The schema was consolidated into one baseline per module before first deployment (ADR 0010); from
the first deployment on, applied changesets are immutable and every change is a new file. No
infrastructure deletion is implied.

- `@Transactional` goes on application-service methods, not on repositories or controllers.
- `OutboxWriter.append(ctx, message)` is `Propagation.MANDATORY`: call it inside the business transaction, in
  the same method that changes the data. Same for `InboxGuard` and `AuditRecorder`. Never publish to Kafka
  directly from business code.
- Optimistic concurrency: a `version` column, `UPDATE ... WHERE id = :id AND version = :v`, then
  `JdbcSupport.requireUpdated`; wrap read-modify-write in `RetryingTransactions` when retrying makes sense.

## AOP annotations (decision T8)

Put business AOP annotations on public methods of `@Service` beans in an `..application..` package (ArchUnit).
Place `@RateLimited` on public controller methods in `..web..`. HTTP throttling runs before the use case. Never call an
annotated method through `this` from the same class (ArchUnit detects it): the proxy is skipped and the aspect
silently does nothing. Data-dependent authorization ("only the author") is an explicit
`authorizationService.require(...)` call, not an annotation.

| Order (outer first) | Annotation               | Use for                                                   | Not for |
| ------------------- | ------------------------ | --------------------------------------------------------- | ------- |
| 1                   | `@LogExecution`          | timing/outcome of operator-relevant operations            | metrics (use `@Observed`), debugging |
| 2                   | `@RequiresFeature`         | releasing a whole operation behind a typed flag           | per-user experiments, branches inside a method |
| 3                   | `@RateLimited`           | expensive/abusable operations, per actor by default       | global API limits (gateway/BFF) |
| 4                   | `@RequiresPermission`    | "who may call this" rules                                 | rules that depend on loaded data |
| 5                   | `@Idempotent`            | client-retried creates/sends (`Idempotency-Key`)          | naturally idempotent PUT/upsert, reads |
| 6                   | `@DistributedLock`       | serialising work row locks cannot cover                   | single-row updates (use `version`) |
| 7                   | `@Transactional`         | every state-changing use case                             | controllers, repositories |
| 8                   | `@Audited`               | state changes an auditor must reconstruct (needs 7)       | reads, failures |
| 9 (innermost)       | `@Observed` (Micrometer) | metrics + span of a use case                              | - |

Why this order: see `AspectOrder` Javadoc and `docs/architecture/backend.md`. Changing it is a breaking
decision; `AspectOrderingTest` pins it.

## How to add...

Recipes for a feature, module, endpoint, event, migration, config property or feature
flag, with every edit point: [how to add](docs/guide/new-module.md#12-how-to-add). Read the matching one
first. Rules that always apply:

- A feature is a package in the module that owns that lifecycle, not a new module.
- A controller of classes, exams or My learning carries `@FeatureSwitched` (ADR 0026).
- Endpoints are unauthenticated only with `@PublicEndpoint` (rare). Role to permission is data in
  `role_permission`, never a configuration property.
- A new permission is granted to `platform-admin` in the changeset that adds it: an administrator has full
  rights. The workers' own permissions (result writes and the service-only key reads) are the exception;
  `AdministratorPermissionsTest` enforces both.
- Event consumers have a unique, stable `consumerName()`. A breaking payload change is a new version,
  publishing both during migration.
- **A migration**: every changeset lives in `trellis-app` (ADR 0011), never in a business module. Schema change
  = new formatted-SQL file
  `trellis-app/src/main/resources/db/changelog/schema/<module>/NNN-<change>.sql`, included at the end of that module's section of the shared `db/changelog/db.changelog-schema.yaml` (each environment has its own master that includes it; one schema for every environment, environments differ only by data: dev-only seed data goes in `db/changelog/data/dev/NNN-<name>.sql`, id `dev-NNN-<name>`, included by `db.changelog-dev.yaml`).
  One changeset per file, id `<module>-<NNN>-<change>` matching the file, author `tam.nguyenthanh`, a
  `--comment` saying why and a working `--rollback` (ADR 0010). Never edit an applied changeset. There is
  no backfill framework: a small data fix is a changeset; a large or resumable one needs its own reviewed design.
## Testing (decision T5)

Guardrail tests and what each pins: [platform guardrail tests](docs/guide/java-testing-conventions.md#platform-guardrail-tests).
`ConfigClassificationTest` is never disabled. Java must match the
shared vectors in `contracts/testdata/*.json` (`SharedVectorsTest`).
Maintain owner-authorized
feature suites; changes add feature tests for the rules they add or change (testing policy above). Follow the focused behavior, fixture and SQL
rules in [Java and JUnit conventions](docs/guide/java-testing-conventions.md).

- Name test classes `*Test`, including integration tests; use no `IT` suffix.
- Use `// Given`, `// When`, `// Then` to separate setup, action and assertions; omit an empty setup
  section and use `// When & Then` when an exception assertion is the only action.
- Each test covers one meaningful behavior, runs independently and asserts observable outcomes.
  Preserve database assertions, transaction boundaries, concurrency coordination and failure cases.
- Prefer existing repositories and real integration collaborators for fixtures and persisted-state
  checks. Use focused JDBC only when no equivalent repository API exists or a historical schema or
  constraint must be exercised directly; explain the reason locally. Do not add production APIs just
  to eliminate SQL from a migration test.
- Shared application tests use `PostgresTestcontainer` (Docker required). Legacy migration tests
  may own isolated containers and connections, managed by JUnit/Testcontainers lifecycle hooks.
- Run formatting and verification sequentially: `./gradlew spotlessApply`, then the targeted test,
  then `./gradlew build` when required by the scope. Do not run the mutating formatter alongside
  compilation/tests or combine it with `build` in one invocation. Record exact commands/results;
  investigate failures and list unresolved or unverified cases without weakening assertions.


### YAML configuration layout

`trellis-app/src/main/resources/application.yml` imports shared defaults from `config/*.yml`
grouped by persistence, security, identity, rate limiting, events, observability and web.
Environment profiles contain overrides and environment-specific connections/secrets. Do not add
operational profiles; one-shot setup is the `trellis.setup.enabled` switch, and beans that must not run
in it carry `@ConditionalOnServingApp`. Classify new trellis keys in
SensitiveProperties.
ConfigClassificationTest scans both application YAML and functional config YAML.
