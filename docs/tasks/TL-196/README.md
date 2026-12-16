# TL-196 — [BE] Merge platform, platform-events and platform-web into one trellis-platform module

Jira: [TL-196](https://tama-nguyen.atlassian.net/browse/TL-196).

Jira status: To Do, read 2026-12-15. Repository: consolidated local implementation on
`refactor/TL-196-merge-platform-modules`; applied to `feat/TL-195-maintenance-mode` for
review. The convention-review fixes and owner-requested transaction package rename are included in the consolidated implementation; the current TL-195 checkout keeps their applied diff for review. By owner instruction, this branch starts from PR
[#18](https://github.com/trellis-lms/trellis-backend/pull/18), `bc98a8e`, rather than waiting for
its merge into main. The runtime maintenance-mode changes are preserved. One local implementation
commit contains this index; no push or Jira status transition was made. A Jira comment records
the repository, local branch and owner-approved PR base. The implementation diff is also applied uncommitted
to the owner's original checkout on `feat/TL-195-maintenance-mode` for direct IDE review.

| Document or area | Purpose/status | Impact | Relevant commits |
| --- | --- | --- | --- |
| [ADR 0014](../../adr/0014-single-platform-module.md) | Accepted consolidation decision | Single Gradle platform module; preserved events/web packages and common boundary | Base `bc98a8e`; consolidated implementation commit containing this index |
| [Module map](../../architecture/backend.md#13-module-map), [rename guide](../../guide/rename-module.md), [delivery](../../architecture/delivery.md) | Updated build/runtime ownership | Settings, dependency edges, module generator, docs and historical path references | Consolidated implementation commit containing this index |
| [Breaking change](../../how/breaking-changes.md#spring-infrastructure-now-uses-one-gradle-module) | Copying/migration instructions | Removed Gradle paths; packages, beans, config and contracts unchanged | Consolidated implementation commit containing this index |
| Source/resources and guardrails | Moved using git mv; merged auto-configuration imports | Events + HTTP in platform; servlet conditions and non-web setup/consumer checks | Consolidated implementation commit containing this index |

## Reference audit

- Settings and root Gradle comments, four consumer build files and the new-module build template
  now use one platform dependency. No duplicates remain.
- Architecture/assembly docs and task plans for TL-7, TL-11, TL-113, TL-116, TL-117, TL-163,
  TL-169 and TL-170 use the consolidated module path; historical counts and commit subjects stay intact.
- ADR 0004's accepted body remains historical under ADR 0001; its status links to the superseding
  module/classpath decision in ADR 0014. The old commit subject in TL-11 is historical evidence. The removed Gradle names also appear
  intentionally in ArchitectureTest's denylist to prevent their reintroduction; their Java packages remain allowed.
- Liquibase changeset IDs containing the old event-module spelling remain untouched. They identify
  applied changesets, not Gradle dependencies. No schema, database documentation or common source changed.
- GitHub workflows, Dockerfiles, qodana config and other CI/dev scripts contain no removed module
  paths. Their existing module/report globs need no changes. Generated contracts are untouched; the handwritten TypeScript generator comment now names the merged platform scalar.

### Each pre-change non-source match

| File | Handling |
| --- | --- |
| [contracts/codegen/typescript/generate.mjs](../../../contracts/codegen/typescript/generate.mjs) | Updated a handwritten ownership comment only; generated output is unchanged. |
| [AGENTS.md](../../../AGENTS.md) | Updated repo map, module-path example and auto-configuration wording. |
| [build-logic/scripts/dev/new_module/templates/build.gradle.kts.tmpl](../../../build-logic/scripts/dev/new_module/templates/build.gradle.kts.tmpl) | Removed obsolete dependencies/entries or updated the module-path example. |
| [build.gradle.kts](../../../build.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |
| [docs/adr/0004-persistence-jpa.md](../../adr/0004-persistence-jpa.md) | Kept accepted body as historical evidence; status links to ADR 0014. |
| [docs/architecture/backend.md](../../architecture/backend.md) | Updated module table, dependency diagram and GraphQL ownership references. |
| [docs/architecture/trellis-app-docs.md](../../architecture/trellis-app-docs.md) | Updated assembly table, dependency diagram, sequence labels and ownership text. |
| [docs/tasks/TL-11/README.md](../TL-11/README.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-11/plan-entity-per-table.md](../TL-11/plan-entity-per-table.md) | Updated module ownership references; preserved the historical commit subject. |
| [docs/tasks/TL-113/plan-rate-limiting.md](../TL-113/plan-rate-limiting.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-116/plan-grant-targets-and-identity-compatibility.md](../TL-116/plan-grant-targets-and-identity-compatibility.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-117/plan-refactor-security-tests.md](../TL-117/plan-refactor-security-tests.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-117/review-phase1-authorization.md](../TL-117/review-phase1-authorization.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-163/README.md](../TL-163/README.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-163/plan-single-active-session.md](../TL-163/plan-single-active-session.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-169/README.md](../TL-169/README.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-169/plan-audience-preview.md](../TL-169/plan-audience-preview.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-169/plan-centralized-messages.md](../TL-169/plan-centralized-messages.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-170/README.md](../TL-170/README.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-7/README.md](../TL-7/README.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [docs/tasks/TL-7/plan-video-learner-account-and-progress.md](../TL-7/plan-video-learner-account-and-progress.md) | Updated module-path/package references; retained historical test totals and commit SHAs. |
| [settings.gradle.kts](../../../settings.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |
| [trellis-app/build.gradle.kts](../../../trellis-app/build.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |
| [trellis-identity/build.gradle.kts](../../../trellis-identity/build.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |
| [trellis-learning-content/build.gradle.kts](../../../trellis-learning-content/build.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |
| [trellis-notification/build.gradle.kts](../../../trellis-notification/build.gradle.kts) | Removed obsolete dependencies/entries or updated the module-path example. |

## Verification

Executed sequentially with JDK 21 (`export JAVA_HOME=$(/usr/libexec/java_home -v 21)`):

1. `./gradlew spotlessApply` — passed.
2. `./gradlew build` — passed in 1m 56s; 478 tests (app 390, identity 65, common 18,
   platform 5), no failures/errors/skips, plus the passing API contract drift check. The platform
   tests include both non-servlet setup and consumer contexts; HTTP beans are absent.
3. `build-logic/scripts/contracts/generate.sh --check` — passed for Python and TypeScript;
   generated contract output is unchanged.
4. `build-logic/scripts/dev/trellis-dev.sh up` — minimal profile PostgreSQL healthy, isolated
   worktree slot 2 (`trellis-s2`), port 17432. No Docker command overlapped the Gradle build.
5. `TRELLIS_DB_URL=jdbc:postgresql://localhost:17432/trellis TRELLIS_SETUP_ENABLED=true
   SPRING_MAIN_WEB_APPLICATION_TYPE=none ./gradlew :trellis-app:bootRun` — passed, setup finished
   and exited 0 without a servlet server.
6. `TRELLIS_DB_URL=jdbc:postgresql://localhost:17432/trellis TRELLIS_SERVER_PORT=55263
   TRELLIS_MANAGEMENT_PORT=55264 ./gradlew :trellis-app:bootRun` — started successfully;
   `GET http://127.0.0.1:55264/actuator/health` returned HTTP 200 with `status: UP`.
   Listeners bound to loopback. Stopped with Ctrl-C after the check; both ports verified closed.
7. `build-logic/scripts/dev/trellis-dev.sh down` — removed this test stack, keeping its volume.

Moved using git mv: 97 Java files (96 main, 1 test) and 1 GraphQL resource. The two source
AutoConfiguration.imports files were merged into the existing platform file, preserving all eight
unique entries. Three moved Java files have only catalogue ownership comments or the servlet
condition added; all other moved Java files retain their original contents. One new non-servlet
platform guardrail test was added. No common, schema or generated-contract changes.

Logs: `/tmp/tl196-{spotless,build,contracts,stack,setup,bootrun,stack-down}.log`.
The move manifest and exhaustive reference scan are under `/tmp/tl196-*`; these are local evidence,
not repository artifacts.


## Convention review (2026-12-15)

- Compared all 187 pre-existing platform Java files after mapping old paths into the merged
  module. Only two ownership comments and the servlet condition on WebSecurityAutoConfiguration
  differ; no method bodies, packages, bean names or configuration keys changed. All eight
  auto-configuration registrations and the GraphQL resource are preserved without duplicates.
- Resolved the original base and merged app's external dependencies, including versions:
  compile classpath 146 modules, runtime 198, test runtime 243. Each set matches exactly.
  All 25 explicit dependency declarations retain the required exposure, including Kafka as api.
- Extended the existing dissolved-module guardrail to include the two removed Gradle projects,
  while retaining their Java packages. No assertion or integration scenario was removed.
- Updated the new non-servlet guardrail to use immutable Lombok val locals and Given/When/Then.
- Corrected the module-directory explanation and duplicate package-area wording in the audience
  preview plan. Updated impact indexes for historical plans whose module references had changed.
- Reference audit found no executable stale dependency or path. Remaining old names are limited
  to migration guidance, the exact Jira title, the architecture denylist, immutable Liquibase IDs
  and explicitly superseded historical evidence. Common/schema/generated files are unchanged.

Review verification in the owner's current checkout, with JDK 21 and sequential execution:

- `./gradlew spotlessApply` — passed.
- `./gradlew :trellis-platform:test :trellis-app:test --tests '*NonServletAutoConfigurationTest'
  --tests '*EnvelopeContractTest' --tests '*ArchitectureTest'` — passed.
- `./gradlew build` — passed in 1m 52s; 478 tests, no failures/errors/skips, plus the API contract check.
- `build-logic/scripts/contracts/generate.sh --check` — Python and TypeScript passed.
- Case-insensitive full-source/config/documentation reference audit — 10 remaining lines, all
  intentionally classified above. No executable dependency/path refers to a removed module.
- `git diff --check` — passed. The current branch remains `feat/TL-195-maintenance-mode` at
  `bc98a8e`; no commit, push, staging or Jira write was made during this review.

The earlier setup/bootRun smoke remains applicable: the review changes only tests and documentation,
not production code or dependency wiring. Review logs are `/tmp/tl196-review-*.log`; the reference
classification is `/tmp/tl196-review-reference-audit.json`.


## Owner-requested transaction package name

The owner requested a readable folder name after convention review. The three transaction helper
classes move from the abbreviated tx package to `io.trellis.platform.persistence.transaction`;
PersistenceAutoConfiguration imports follow the move. Class names, bean names, method bodies,
`trellis.persistence.tx-retry.*` configuration and `trellis.tx.retries` metrics are unchanged.
This Java import migration is recorded in the breaking-change entry. The rename and convention
review fixes are consolidated into the single implementation commit on the TL-196 branch.

PersistenceAutoConfiguration now declares the retry-properties bean explicitly under its original
fully qualified bean name. This preserves name-based lookup after the class package move; Spring
still injects the same typed values. The transaction helper method bodies are unchanged.

Consolidation verification after the package move (JDK 21, sequential): Spotless passed;
focused persistence/non-servlet/config/architecture tests passed; full `./gradlew build` passed
in 1m 58s (479 tests, no failures/errors/skips, plus API contract check); contract generator
`--check` passed for Python and TypeScript. The new persistence guardrail verifies lookup by the
original bean name, binding through the existing retry key and creation of the retry helper.
Source comparison confirms the three helper class bodies differ only in their package declaration.
Logs: `/tmp/tl196-transaction-{spotless,targeted,build,contracts}.log`.
