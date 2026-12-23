# TL-130 — [ADM-006] Expose audit explorer and privacy administration

Jira: [TL-130](https://tama-nguyen.atlassian.net/browse/TL-130). Planned 2026-12-15, Sprint 01.
Repository status: backend and SDK implementation committed locally on `feat/TL-130-audit-explorer` for owner review; not pushed. Jira still To Do (read 2026-12-15); no status transition was made. A Jira comment records the backend and SDK review branches.

Scope moved out of this ticket: the privacy-request status moved to TL-62 and the tracing link
moved to TL-63. Portal gating stays with TL-125. The web screen (plan section 3) is a separate
change in trellis-web and is not part of this branch.

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| [Audit explorer plan](plan-audit-explorer.md) | Backend scope (sections 1, 2, 4, 5), index decisions with query-plan evidence, deviations | `audit_event`, `security_event`, REST `/api/platform/audit-events`, `/api/platform/audit-events/export`, `/api/platform/security-events`, `/api/platform/audit-settings`, permission `platform.audit:export`, config `trellis.audit.*`, rate-limit policy `platform-audit-export`, OpenAPI and client packages | this commit (the whole backend work, squashed on `feat/TL-130-audit-explorer`); SDK `2b31efb`, `e5d0c85` |

## Review scope and evidence

Completed: security-event search with all filters and keyset paging; bounded CSV audit export with
separate global `platform.audit:export`, per-actor `platform-audit-export` bandwidth, formula/quote
escaping, export audit row and private/no-store response; read-only audit settings with nullable
ISO duration retention and no purge. OpenAPI, npm/Python packages and the trellis-ai SDK were
regenerated. SDK review checkout: `/Users/tam/Documents/projects/trellis-lms/trellis-ai-tl130`, branch
`feat/TL-130-audit-explorer` from `origin/main`; the original trellis-ai checkout remains clean on
TL-127, preserving its user-admin client. The web screen remains the separate change described in plan section 3, after TL-114;
this backend branch does not claim the whole Jira story or its portal UI is Done.

Validation: `./gradlew spotlessApply`, focused audit/security/export and guardrail tests,
`./gradlew build`, `exportApiContracts`, contract generation/check, npm package build, DBML parser;
Python SDK ruff/mypy/pytest. The generated CSV method is exercised with a real CSV response via
an HTTP mock transport. Implementation commits are listed below; no push was made.

On a disposable PostgreSQL 17 database, the included Liquibase SQL applied successfully. With
500,000 synthetic security events and five rare outcomes, `EXPLAIN (ANALYZE, BUFFERS)` measured
20.705 ms before the new indexes and 0.039 ms after for outcome + descending id + limit 51.
Rare actor/action/error/correlation queries used their indexes in 0.012–0.031 ms; common outcome
used an ordered index scan in 0.025 ms. These are synthetic local measurements, not production
latency guarantees. The temporary database/container was removed; no user database was changed.

## Convention review and fixes (2026-12-15)

- Preserved every existing OpenAPI operationId, including `audit_event.search()`; the new security
  search and audit-settings operations now have explicit unique ids. The SDK regression calls the
  original search method and checks CSV and typed 422 responses.
- New security-event ids are canonical decimal strings on the wire, per ADR 0004. Existing audit
  int64 ids stay unchanged. Security cursor paging is covered with multiple pages and string ids.
- Python response decoding now uses the same selected success response/media type as its declared
  type; a later text response cannot accidentally change a selected JSON response into raw text.
  Removed the unused CSV TypeAdapter. Four generator tests run from the contract-generation script.
- Moved configuration into app/config, controllers into platform/web, and entity mapping into a
  package-private persistence mapper; settings use an application view plus a transport mapper.
  Retention is a typed Duration; export bandwidth also has an explicit environment placeholder.
- Replaced the synthetic cap-only mock with real PostgreSQL/HTTP tests at 10,000 and 10,001 rows,
  including no CSV/disclosure-success audit on rejection. Added read-without-export permission and
  scoped-only permission checks across the operator endpoints. Fixture bulk SQL is confined to tests
  because no production bulk-recorder API exists. The narrow mock test is superseded by this coverage.

Review verification: separate Spotless, focused audit/security/architecture/message/config tests,
API export plus generated-package drift checks, npm package build, full Gradle build, DBML syntax,
and SDK format/lint/mypy/pytest (59 passed, 5 infrastructure integration tests deselected).
TL-176 planning notes remain untracked and outside these commits; the original TL-127 checkout was not edited.


## Local review commits (2026-12-15)

Backend: the work is one squashed commit on `feat/TL-130-audit-explorer` (this commit). It covers the
plan, audit filters, the Python generator fix, the controller-convention and explicit ETag parser
refactors, and the explorer, export and contracts.

SDK checkout `trellis-ai-tl130`:

- `2b31efb` — generated audit/security/settings client and HTTP contract regression tests.
- `e5d0c85` — compare stable transcript status values in the worker instead of generated enum names.

Final verification: separate `./gradlew spotlessApply`, `./gradlew build` (passed), four Python
code-generator tests (passed), SDK `uv run ruff format --check`, `uv run ruff check`, `uv run mypy`
and `uv run pytest` (59 passed, 5 infrastructure integration tests deselected). These commits are
local only; Jira status and remote branches were not changed.
