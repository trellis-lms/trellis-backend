# TL-202 — [BE] Permission table: Liquibase owns the catalog, verified against code at startup

Jira: [TL-202](https://tama-nguyen.atlassian.net/browse/TL-202). Status: To Do (Sprint 02).
Repository: `feat/TL-202-permission-catalog`, based on `main` (no assessment code; the assessment PR adds its own `question-set:*` rows). PR: see the branch's pull request.

| Document | Purpose / status | Affected areas | Commits |
| --- | --- | --- | --- |
| [permission-table-plan.md](permission-table-plan.md) | Current (2026-12-19): Liquibase owns the `permission` table, startup verifier checks it against `@PermissionCatalog`. Supersedes the registry-only revision and the sync-from-code draft. | identity migration 018, DBML, `PermissionCatalogVerifier`, `PermissionEntity`/`PermissionRepository`, `/api/permissions`, common `@PermissionCatalog(module)`, platform scanner, module generator, contracts, breaking-changes | none yet |

The untracked `docs/tasks/TL-176/` is unrelated and preserved.
